package com.chatroom.net;

import com.chatroom.config.AppConfig;
import com.chatroom.common.Constants;
import com.chatroom.common.ErrorCode;
import com.chatroom.protocol.ConnState;
import com.chatroom.protocol.MessageCodec;
import com.chatroom.protocol.MessageHeader;
import com.chatroom.protocol.MessageType;
import com.chatroom.service.MessageDispatcher;
import com.chatroom.thread.Task;
import com.chatroom.thread.WorkerPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class NioServer {
    private static final Logger logger = LoggerFactory.getLogger(NioServer.class);

    private final AppConfig.ServerConfig serverConfig;
    private final AppConfig.HeartbeatConfig heartbeatConfig;
    private final ConnectionManager connectionManager;
    private final WorkerPool workerPool;
    private final TimerWheel timerWheel;
    private final MessageDispatcher dispatcher;

    private ServerSocketChannel serverChannel;
    private Selector selector;
    private volatile boolean running;

    public NioServer(AppConfig.ServerConfig serverConfig, AppConfig.HeartbeatConfig heartbeatConfig,
                     ConnectionManager connectionManager, WorkerPool workerPool,
                     TimerWheel timerWheel, MessageDispatcher dispatcher) {
        this.serverConfig = serverConfig;
        this.heartbeatConfig = heartbeatConfig;
        this.connectionManager = connectionManager;
        this.workerPool = workerPool;
        this.timerWheel = timerWheel;
        this.dispatcher = dispatcher;
    }

    public void start() throws IOException {
        selector = Selector.open();

        serverChannel = ServerSocketChannel.open();
        serverChannel.configureBlocking(false);
        serverChannel.bind(new InetSocketAddress(serverConfig.getHost(), serverConfig.getPort()), serverConfig.getBacklog());
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);

        running = true;
        timerWheel.start();

        logger.info("NioServer started on {}:{}", serverConfig.getHost(), serverConfig.getPort());

        workerPool.scheduleAtFixedRate(() -> {
            if (running) {
                connectionManager.cleanIdleConnections(heartbeatConfig.getServerTimeoutSeconds());
            }
        }, heartbeatConfig.getServerTimeoutSeconds(), heartbeatConfig.getServerTimeoutSeconds(),
                java.util.concurrent.TimeUnit.SECONDS);

        eventLoop();
    }

    private void eventLoop() {
        while (running) {
            try {
                int readyChannels = selector.select(100);
                if (readyChannels == 0) {
                    continue;
                }

                Set<SelectionKey> selectedKeys = selector.selectedKeys();
                Iterator<SelectionKey> keyIterator = selectedKeys.iterator();

                while (keyIterator.hasNext()) {
                    SelectionKey key = keyIterator.next();
                    keyIterator.remove();

                    try {
                        if (key.isAcceptable()) {
                            handleAccept(key);
                        }
                        if (key.isReadable()) {
                            handleRead(key);
                        }
                    } catch (CancelledKeyException e) {
                        logger.debug("Key cancelled: {}", key);
                    }
                }
            } catch (IOException e) {
                logger.error("Selector error", e);
            }
        }
    }

    private void handleAccept(SelectionKey key) throws IOException {
        ServerSocketChannel server = (ServerSocketChannel) key.channel();
        SocketChannel clientChannel = server.accept();
        if (clientChannel == null) {
            return;
        }

        clientChannel.configureBlocking(false);
        clientChannel.register(selector, SelectionKey.OP_READ);

        connectionManager.addConnection(clientChannel);

        logger.info("Client connected: {}", clientChannel.getRemoteAddress());
    }

    private void handleRead(SelectionKey key) {
        SocketChannel channel = (SocketChannel) key.channel();
        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null) {
            closeChannel(key, channel);
            return;
        }

        ByteBuffer readBuf = conn.getReadBuffer();
        try {
            int bytesRead = channel.read(readBuf);
            if (bytesRead == -1) {
                handleDisconnect(key, channel);
                return;
            }
            if (bytesRead == 0) {
                return;
            }

            readBuf.flip();

            List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(readBuf);
            for (MessageCodec.DecodedMessage msg : messages) {
                processMessage(channel, conn, msg);
            }

            readBuf.compact();

        } catch (IOException e) {
            logger.warn("Read error on channel: {}", e.getMessage());
            handleDisconnect(key, channel);
        }
    }

    private void processMessage(SocketChannel channel, Connection conn, MessageCodec.DecodedMessage decoded) {
        MessageHeader header = decoded.getHeader();
        int msgTypeCode = header.getMsgType();
        MessageType msgType = MessageType.fromCode(msgTypeCode);

        if (msgType == null) {
            logger.warn("Unknown message type: {}", msgTypeCode);
            sendError(channel, ErrorCode.ProtocolError, "Unknown message type");
            return;
        }

        if (msgType == MessageType.MSG_HEARTBEAT) {
            conn.updateHeartbeat();
            return;
        }

        if (conn.getState() == ConnState.UNAUTHED) {
            if (msgType != MessageType.MSG_LOGIN) {
                sendError(channel, ErrorCode.PermissionDenied, "Authentication required");
                logger.warn("Unauthenticated message: type={}", msgType);
                return;
            }
        }

        if (conn.getState() == ConnState.KICKED) {
            sendError(channel, ErrorCode.PermissionDenied, "You have been kicked");
            return;
        }

        Task task = new Task(() -> {
            try {
                dispatcher.dispatch(channel, conn, msgType, header, decoded.getBody());
            } catch (Exception e) {
                logger.error("Failed to dispatch message: type={}", msgType, e);
            }
        }, header.getRoomId(), header.getUserId(), channel.hashCode());

        workerPool.submit(task);
    }

    private void sendError(SocketChannel channel, ErrorCode code, String message) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(MessageType.MSG_ERROR.getCode());
        byte[] body = (code.getCode() + ":" + message).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        ByteBuffer packet = MessageCodec.encode(header, body);
        connectionManager.sendToChannel(channel, packet);
    }

    private void handleDisconnect(SelectionKey key, SocketChannel channel) {
        Connection conn = connectionManager.getByChannel(channel);
        if (conn != null && conn.isAuthed() && conn.getUserId() != 0) {
            workerPool.submit(() -> dispatcher.onDisconnect(channel));
        }
        closeChannel(key, channel);
    }

    private void closeChannel(SelectionKey key, SocketChannel channel) {
        if (key != null) {
            key.cancel();
        }
        connectionManager.disconnect(channel);
    }

    public void stop() {
        running = false;
        timerWheel.stop();
        connectionManager.shutdown();
        try {
            if (selector != null) {
                selector.wakeup();
            }
        } catch (Exception ignored) {
        }
        try {
            if (serverChannel != null && serverChannel.isOpen()) {
                serverChannel.close();
            }
        } catch (IOException e) {
            logger.warn("Error closing server channel", e);
        }
        logger.info("NioServer stopped");
    }
}
