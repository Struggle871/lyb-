package com.chatroom.service;

import com.chatroom.common.ErrorCode;
import com.chatroom.common.Result;
import com.chatroom.net.Connection;
import com.chatroom.net.ConnectionManager;
import com.chatroom.protocol.MessageHeader;
import com.chatroom.protocol.MessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.channels.SocketChannel;

public class MessageDispatcher {
    private static final Logger logger = LoggerFactory.getLogger(MessageDispatcher.class);

    private final AuthService authService;
    private final RoomService roomService;
    private final DanmakuService danmakuService;
    private final ConnectionManager connectionManager;

    public MessageDispatcher(AuthService authService, RoomService roomService,
                             DanmakuService danmakuService, ConnectionManager connectionManager) {
        this.authService = authService;
        this.roomService = roomService;
        this.danmakuService = danmakuService;
        this.connectionManager = connectionManager;
    }

    public void dispatch(SocketChannel channel, Connection conn, MessageType msgType,
                         MessageHeader header, byte[] body) {
        long userId = conn.getUserId();
        long roomId = header.getRoomId();

        switch (msgType) {
            case MSG_LOGIN: {
                String bodyStr = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                String[] parts = bodyStr.split(":", 2);
                if (parts.length == 2) {
                    Result<AuthService.LoginResult> result = authService.handleLogin(channel, parts[0], parts[1]);
                    if (result.isOk()) {
                        AuthService.LoginResult loginResult = result.getValue();
                        String respBody = loginResult.getUserId() + ":" + loginResult.getToken() + ":" + loginResult.getRole();
                        sendResponse(channel, MessageType.MSG_LOGIN_RESP, respBody.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    } else {
                        sendError(channel, result.getCode(), result.getMessage());
                    }
                } else {
                    sendError(channel, ErrorCode.InvalidArgument, "Invalid login format");
                }
                break;
            }
            case MSG_LOGOUT: {
                authService.handleLogout(channel);
                break;
            }
            case MSG_DANMAKU: {
                String bodyStr = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                String[] parts = bodyStr.split("\\|", 2);
                long danmakuRoomId = parts.length == 2 ? header.getRoomId() : roomId;
                String content = parts.length == 2 ? parts[1] : bodyStr;
                Result<Void> result = danmakuService.processDanmaku(channel, danmakuRoomId, userId, "", content);
                if (!result.isOk()) {
                    sendError(channel, result.getCode(), result.getMessage());
                }
                break;
            }
            case MSG_JOIN_ROOM: {
                String bodyStr = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                try {
                    long joinRoomId = Long.parseLong(bodyStr);
                    Result<Void> result = roomService.joinRoom(channel, joinRoomId, userId);
                    if (result.isOk()) {
                        sendResponse(channel, MessageType.MSG_JOIN_ROOM, joinRoomId,
                                new byte[0]);
                    } else {
                        sendError(channel, result.getCode(), result.getMessage());
                    }
                } catch (NumberFormatException e) {
                    sendError(channel, ErrorCode.InvalidArgument, "Invalid room id");
                }
                break;
            }
            case MSG_LEAVE_ROOM: {
                Result<Void> result = roomService.leaveRoom(channel, roomId != 0 ? roomId : conn.getRoomId(), userId);
                if (!result.isOk()) {
                    sendError(channel, result.getCode(), result.getMessage());
                }
                break;
            }
            case MSG_ROOM_CREATE: {
                String roomName = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                Result<com.chatroom.model.Room> result = roomService.createRoom(userId, roomName);
                if (result.isOk()) {
                    String resp = String.valueOf(result.getValue().getId());
                    sendResponse(channel, MessageType.MSG_ROOM_CREATE, resp.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                } else {
                    sendError(channel, result.getCode(), result.getMessage());
                }
                break;
            }
            case MSG_ROOM_CLOSE: {
                Result<Void> result = roomService.closeRoom(roomId, userId);
                if (!result.isOk()) {
                    sendError(channel, result.getCode(), result.getMessage());
                }
                break;
            }
            case MSG_KICK: {
                String bodyStr = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                String[] parts = bodyStr.split(":", 2);
                if (parts.length == 2) {
                    try {
                        long targetUserId = Long.parseLong(parts[0]);
                        String reason = parts[1];
                        Result<Void> result = authService.handleKick(userId, targetUserId, roomId, reason);
                        if (!result.isOk()) {
                            sendError(channel, result.getCode(), result.getMessage());
                        }
                    } catch (NumberFormatException e) {
                        sendError(channel, ErrorCode.InvalidArgument, "Invalid target user id");
                    }
                } else {
                    sendError(channel, ErrorCode.InvalidArgument, "Invalid kick format");
                }
                break;
            }
            case MSG_STREAM_START:
                handleStreamStart(channel, conn, roomId, userId);
                break;
            case MSG_STREAM_STOP:
                handleStreamStop(channel, conn, roomId, userId);
                break;
            case MSG_STREAM_FRAME:
                handleStreamFrame(conn, roomId, userId, body);
                break;
            default:
                logger.warn("Unhandled message type: {}", msgType);
                sendError(channel, ErrorCode.InvalidArgument, "Unsupported message type");
        }
    }

    private void handleStreamStart(SocketChannel channel, Connection conn, long roomId, long userId) {
        if (conn.getRoomId() != roomId) {
            sendError(channel, ErrorCode.PermissionDenied, "Not in this room");
            return;
        }
        com.chatroom.data.redis.RedisClient.getInstance()
                .hset("room:stream:" + roomId, "broadcaster", String.valueOf(userId));
        com.chatroom.data.redis.RedisClient.getInstance()
                .hset("room:stream:" + roomId, "status", "live");

        java.nio.ByteBuffer notifyBuf = com.chatroom.protocol.MessageCodec.encode(
                buildHeader(MessageType.MSG_STREAM_START, roomId),
                String.valueOf(userId).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        connectionManager.broadcast(roomId, notifyBuf);

        logger.info("Stream started: roomId={}, userId={}", roomId, userId);
    }

    private void handleStreamStop(SocketChannel channel, Connection conn, long roomId, long userId) {
        if (conn.getRoomId() != roomId) {
            sendError(channel, ErrorCode.PermissionDenied, "Not in this room");
            return;
        }
        com.chatroom.data.redis.RedisClient.getInstance()
                .del("room:stream:" + roomId);

        java.nio.ByteBuffer notifyBuf = com.chatroom.protocol.MessageCodec.encode(
                buildHeader(MessageType.MSG_STREAM_STOP, roomId),
                new byte[0]);
        connectionManager.broadcast(roomId, notifyBuf);

        logger.info("Stream stopped: roomId={}, userId={}", roomId, userId);
    }

    private void handleStreamFrame(Connection conn, long roomId, long userId, byte[] frameData) {
        if (conn.getRoomId() != roomId) {
            return;
        }
        java.nio.ByteBuffer frameBuf = com.chatroom.protocol.MessageCodec.encode(
                buildHeader(MessageType.MSG_STREAM_FRAME, roomId), frameData);
        connectionManager.broadcast(roomId, frameBuf);
    }

    private MessageHeader buildHeader(MessageType type, long roomId) {
        MessageHeader header = new MessageHeader();
        header.setMsgType(type.getCode());
        header.setRoomId(roomId);
        return header;
    }

    public void onDisconnect(SocketChannel channel) {
        Connection conn = authService != null ? null : null;
        try {
            authService.handleLogout(channel);
        } catch (Exception e) {
            logger.warn("Failed to handle logout on disconnect", e);
        }
    }

    private void sendResponse(SocketChannel channel, MessageType msgType, byte[] body) {
        sendResponse(channel, msgType, 0, body);
    }

    private void sendResponse(SocketChannel channel, MessageType msgType, long roomId, byte[] body) {
        try {
            MessageHeader header = new MessageHeader();
            header.setMsgType(msgType.getCode());
            header.setRoomId(roomId);
            java.nio.ByteBuffer packet = com.chatroom.protocol.MessageCodec.encode(header, body);
            channel.write(packet);
        } catch (Exception e) {
            logger.error("Failed to send response: type={}", msgType, e);
        }
    }

    private void sendError(SocketChannel channel, ErrorCode code, String message) {
        try {
            MessageHeader header = new MessageHeader();
            header.setMsgType(MessageType.MSG_ERROR.getCode());
            byte[] body = (code.getCode() + ":" + message).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            java.nio.ByteBuffer packet = com.chatroom.protocol.MessageCodec.encode(header, body);
            channel.write(packet);
        } catch (Exception e) {
            logger.error("Failed to send error response", e);
        }
    }
}
