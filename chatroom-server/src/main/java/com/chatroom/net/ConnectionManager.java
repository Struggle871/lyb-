package com.chatroom.net;

import com.chatroom.data.redis.RedisClient;
import com.chatroom.protocol.ConnState;
import com.chatroom.protocol.MessageHeader;
import com.chatroom.protocol.MessageCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private static final Logger logger = LoggerFactory.getLogger(ConnectionManager.class);

    private final ConcurrentHashMap<SocketChannel, Connection> channelToConn;
    private final ConcurrentHashMap<Long, SocketChannel> userIdToChannel;

    public ConnectionManager() {
        this.channelToConn = new ConcurrentHashMap<>();
        this.userIdToChannel = new ConcurrentHashMap<>();
    }

    public void addConnection(SocketChannel channel) {
        Connection conn = new Connection(channel);
        channelToConn.put(channel, conn);
        logger.debug("Connection added: {}", channel);
    }

    public void removeConnection(SocketChannel channel) {
        Connection conn = channelToConn.remove(channel);
        if (conn != null) {
            if (conn.getUserId() != 0) {
                userIdToChannel.remove(conn.getUserId());
            }
            logger.debug("Connection removed: userId={}", conn.getUserId());
        }
    }

    public Connection getByChannel(SocketChannel channel) {
        return channelToConn.get(channel);
    }

    public Connection getByUserId(long userId) {
        SocketChannel channel = userIdToChannel.get(userId);
        if (channel != null) {
            return channelToConn.get(channel);
        }
        return null;
    }

    public void bindUser(long userId, SocketChannel channel) {
        userIdToChannel.put(userId, channel);
    }

    public void unbindUser(long userId) {
        userIdToChannel.remove(userId);
    }

    public Set<Long> getOnlineUsers(long roomId) {
        RedisClient redis = RedisClient.getInstance();
        Set<String> members = redis.smembers("room:online:" + roomId);
        if (members == null) {
            return Collections.emptySet();
        }
        Set<Long> userIds = new HashSet<>();
        for (String member : members) {
            try {
                userIds.add(Long.parseLong(member));
            } catch (NumberFormatException ignored) {
            }
        }
        return userIds;
    }

    public void addUserToRoom(long roomId, long userId) {
        RedisClient redis = RedisClient.getInstance();
        redis.sadd("room:online:" + roomId, String.valueOf(userId));
    }

    public void removeUserFromRoom(long roomId, long userId) {
        RedisClient redis = RedisClient.getInstance();
        redis.srem("room:online:" + roomId, String.valueOf(userId));
    }

    public void broadcast(long roomId, ByteBuffer data) {
        Set<Long> onlineUsers = getOnlineUsers(roomId);
        if (onlineUsers.isEmpty()) {
            return;
        }
        byte[] bytes = new byte[data.remaining()];
        data.get(bytes);

        for (Long userId : onlineUsers) {
            SocketChannel channel = userIdToChannel.get(userId);
            if (channel != null) {
                Connection conn = channelToConn.get(channel);
                if (conn != null && conn.isAuthed()) {
                    try {
                        ByteBuffer sendBuf = ByteBuffer.wrap(bytes);
                        while (sendBuf.hasRemaining()) {
                            int written = channel.write(sendBuf);
                            if (written == 0) {
                                break;
                            }
                        }
                    } catch (IOException e) {
                        logger.warn("Failed to send broadcast to userId={}", userId, e);
                    }
                }
            }
        }
    }

    public void sendTo(long userId, ByteBuffer data) {
        SocketChannel channel = userIdToChannel.get(userId);
        if (channel != null) {
            Connection conn = channelToConn.get(channel);
            if (conn != null && conn.isAuthed()) {
                try {
                    while (data.hasRemaining()) {
                        int written = channel.write(data);
                        if (written == 0) {
                            break;
                        }
                    }
                } catch (IOException e) {
                    logger.warn("Failed to send message to userId={}", userId, e);
                }
            }
        }
    }

    public void sendToChannel(SocketChannel channel, ByteBuffer data) {
        if (channel != null && channel.isConnected()) {
            try {
                while (data.hasRemaining()) {
                    int written = channel.write(data);
                    if (written == 0) {
                        break;
                    }
                }
            } catch (IOException e) {
                logger.warn("Failed to send message to channel", e);
            }
        }
    }

    public void cleanIdleConnections(int timeoutSeconds) {
        long now = System.currentTimeMillis();
        long timeoutMs = timeoutSeconds * 1000L;
        List<SocketChannel> toRemove = new ArrayList<>();

        for (Map.Entry<SocketChannel, Connection> entry : channelToConn.entrySet()) {
            Connection conn = entry.getValue();
            long idleTime = now - conn.getLastHeartbeat();
            if (idleTime > timeoutMs) {
                toRemove.add(entry.getKey());
            }
            if (conn.getState() == ConnState.UNAUTHED &&
                    (now - conn.getConnectTime()) > timeoutMs) {
                toRemove.add(entry.getKey());
            }
        }

        for (SocketChannel channel : toRemove) {
            disconnect(channel);
        }

        if (!toRemove.isEmpty()) {
            logger.info("Cleaned {} idle connections", toRemove.size());
        }
    }

    public void disconnect(SocketChannel channel) {
        Connection conn = channelToConn.remove(channel);
        if (conn != null) {
            if (conn.getUserId() != 0) {
                userIdToChannel.remove(conn.getUserId());
            }
            if (conn.getRoomId() != 0) {
                removeUserFromRoom(conn.getRoomId(), conn.getUserId());
            }
            try {
                channel.close();
            } catch (IOException e) {
                logger.warn("Failed to close channel", e);
            }
            logger.debug("Disconnected: userId={}", conn.getUserId());
        }
    }

    public int getConnectionCount() {
        return channelToConn.size();
    }

    public void shutdown() {
        for (SocketChannel channel : channelToConn.keySet()) {
            try {
                channel.close();
            } catch (IOException ignored) {
            }
        }
        channelToConn.clear();
        userIdToChannel.clear();
        logger.info("ConnectionManager shut down");
    }
}
