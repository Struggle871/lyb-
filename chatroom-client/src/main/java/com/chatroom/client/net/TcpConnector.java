package com.chatroom.client.net;

import com.chatroom.client.protocol.MessageCodec;
import com.chatroom.client.protocol.MessageHeader;
import com.chatroom.client.protocol.MessageType;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class TcpConnector {
    private final String host;
    private final int port;
    private SocketChannel channel;
    private final AtomicBoolean running;
    private final ConcurrentLinkedQueue<MessageCodec.DecodedMessage> recvQueue;
    private Consumer<Boolean> connectCallback;
    private Consumer<Exception> errorCallback;

    public TcpConnector(String host, int port) {
        this.host = host;
        this.port = port;
        this.running = new AtomicBoolean(false);
        this.recvQueue = new ConcurrentLinkedQueue<>();
    }

    public void setConnectCallback(Consumer<Boolean> callback) {
        this.connectCallback = callback;
    }

    public void setErrorCallback(Consumer<Exception> callback) {
        this.errorCallback = callback;
    }

    public boolean connect() {
        try {
            channel = SocketChannel.open(new InetSocketAddress(host, port));
            channel.configureBlocking(false);
            running.set(true);
            if (connectCallback != null) {
                connectCallback.accept(true);
            }
            startReaderThread();
            return true;
        } catch (IOException e) {
            if (connectCallback != null) {
                connectCallback.accept(false);
            }
            return false;
        }
    }

    private void startReaderThread() {
        Thread readerThread = new Thread(() -> {
            ByteBuffer readBuf = ByteBuffer.allocate(65536);
            while (running.get()) {
                try {
                    Thread.sleep(10);
                    int bytesRead = channel.read(readBuf);
                    if (bytesRead == -1) {
                        handleDisconnect();
                        break;
                    }
                    if (bytesRead > 0) {
                        readBuf.flip();
                        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(readBuf);
                        for (MessageCodec.DecodedMessage msg : messages) {
                            recvQueue.offer(msg);
                        }
                        readBuf.compact();
                    }
                } catch (IOException e) {
                    handleDisconnect();
                    break;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "client-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void handleDisconnect() {
        running.set(false);
        if (connectCallback != null) {
            connectCallback.accept(false);
        }
    }

    public boolean send(MessageType msgType, long roomId, byte[] body) {
        if (!running.get() || channel == null) {
            return false;
        }
        try {
            MessageHeader header = new MessageHeader();
            header.setMsgType(msgType.getCode());
            header.setRoomId(roomId);

            ByteBuffer packet = MessageCodec.encode(header, body);
            while (packet.hasRemaining()) {
                channel.write(packet);
            }
            return true;
        } catch (IOException e) {
            if (errorCallback != null) {
                errorCallback.accept(e);
            }
            return false;
        }
    }

    public MessageCodec.DecodedMessage pollMessage() {
        return recvQueue.poll();
    }

    public boolean isConnected() {
        return running.get() && channel != null && channel.isConnected();
    }

    public void disconnect() {
        running.set(false);
        try {
            if (channel != null) {
                channel.close();
            }
        } catch (IOException ignored) {
        }
    }
}
