package com.chatroom.service.broadcast;

import com.chatroom.data.redis.RedisClient;
import com.chatroom.net.Connection;
import com.chatroom.net.ConnectionManager;
import com.chatroom.protocol.MessageCodec;
import com.chatroom.protocol.MessageHeader;
import com.chatroom.protocol.MessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Set;

public class BroadcastService {
    private static final Logger logger = LoggerFactory.getLogger(BroadcastService.class);

    private final ConnectionManager connectionManager;

    public BroadcastService(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public void broadcastToRoom(long roomId, MessageType msgType, byte[] body) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(msgType.getCode());
        header.setRoomId(roomId);

        ByteBuffer packet = MessageCodec.encode(header, body);
        connectionManager.broadcast(roomId, packet);
        logger.debug("Broadcast to room={}, msgType={}", roomId, msgType);
    }

    public void sendToUser(long userId, MessageType msgType, byte[] body) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(msgType.getCode());
        header.setUserId(userId);

        ByteBuffer packet = MessageCodec.encode(header, body);
        connectionManager.sendTo(userId, packet);
    }

    public void broadcastDanmaku(long roomId, long fromUserId, String userName,
                                  String content, long sentAt) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(MessageType.MSG_DANMAKU.getCode());
        header.setRoomId(roomId);
        header.setUserId(fromUserId);

        StringBuilder bodyBuilder = new StringBuilder();
        bodyBuilder.append(content);

        byte[] body = bodyBuilder.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        ByteBuffer packet = MessageCodec.encode(header, body);

        Set<Long> onlineUsers = connectionManager.getOnlineUsers(roomId);
        for (Long userId : onlineUsers) {
            if (userId != fromUserId) {
                connectionManager.sendTo(userId, packet.duplicate());
            }
        }
        logger.debug("Danmaku broadcast: room={}, user={}", roomId, fromUserId);
    }

    public void notifyRoomState(long roomId, int state, String title) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(MessageType.MSG_ROOM_STATE_SYNC.getCode());
        header.setRoomId(roomId);

        String body = "{\"state\":" + state + ",\"title\":\"" + title + "\"}";
        byte[] bodyBytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        ByteBuffer packet = MessageCodec.encode(header, bodyBytes);

        connectionManager.broadcast(roomId, packet);
    }
}
