package com.chatroom.service;

import com.chatroom.common.Constants;
import com.chatroom.common.ErrorCode;
import com.chatroom.common.Result;
import com.chatroom.data.redis.RedisClient;
import com.chatroom.data.repository.UserRepository;
import com.chatroom.net.Connection;
import com.chatroom.net.ConnectionManager;
import com.chatroom.protocol.ConnState;
import com.chatroom.util.HashUtil;
import com.chatroom.util.TokenUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.channels.SocketChannel;

public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private static final long TOKEN_EXPIRE_SECONDS = 86400;

    private final UserRepository userRepository;
    private final ConnectionManager connectionManager;
    private final RedisClient redisClient;

    public AuthService(UserRepository userRepository, ConnectionManager connectionManager, RedisClient redisClient) {
        this.userRepository = userRepository;
        this.connectionManager = connectionManager;
        this.redisClient = redisClient;
    }

    public Result<LoginResult> handleLogin(SocketChannel channel, String userName, String passwordHash) {
        if (userName == null || userName.isEmpty()) {
            return Result.fail(ErrorCode.InvalidArgument, "User name is required");
        }
        if (passwordHash == null || passwordHash.isEmpty()) {
            return Result.fail(ErrorCode.InvalidArgument, "Password hash is required");
        }

        UserRepository.UserAuthInfo authInfo = userRepository.findByUserName(userName);
        if (authInfo == null) {
            return Result.fail(ErrorCode.NotFound, "User not found");
        }

        if (!authInfo.passwordHash.equalsIgnoreCase(passwordHash)) {
            return Result.fail(ErrorCode.PermissionDenied, "Invalid password");
        }

        if (authInfo.status != 1) {
            return Result.fail(ErrorCode.PermissionDenied, "User account is disabled");
        }

        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null) {
            return Result.fail(ErrorCode.NetworkError, "Connection not found");
        }

        String token = TokenUtil.generateToken();
        conn.setAuth(authInfo.id, token, authInfo.role);
        connectionManager.bindUser(authInfo.id, channel);

        redisClient.setex("session:" + token, TOKEN_EXPIRE_SECONDS,
                authInfo.id + "|" + userName + "|" + authInfo.role + "|" + System.currentTimeMillis());
        redisClient.setex("online:user:" + authInfo.id, TOKEN_EXPIRE_SECONDS, "1");

        userRepository.updateLoginTime(authInfo.id);

        LoginResult result = new LoginResult(authInfo.id, true, token, "Login success", authInfo.role);
        logger.info("User login success: userId={}, userName={}, role={}", authInfo.id, userName, authInfo.role);
        return Result.ok(result);
    }

    public void handleLogout(SocketChannel channel) {
        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null) {
            return;
        }

        long userId = conn.getUserId();
        if (userId != 0 && conn.getToken() != null) {
            redisClient.del("session:" + conn.getToken());
            redisClient.del("online:user:" + userId);
        }

        if (conn.getRoomId() != 0) {
            connectionManager.removeUserFromRoom(conn.getRoomId(), userId);
        }

        connectionManager.unbindUser(userId);
        conn.reset();
        logger.info("User logged out: userId={}", userId);
    }

    public Result<Void> handleKick(long operatorId, long targetUserId, long roomId, String reason) {
        Connection targetConn = connectionManager.getByUserId(targetUserId);
        if (targetConn == null) {
            return Result.fail(ErrorCode.NotFound, "Target user not online");
        }

        if (targetConn.getRoomId() != roomId) {
            return Result.fail(ErrorCode.InvalidArgument, "Target user is not in this room");
        }

        connectionManager.removeUserFromRoom(roomId, targetUserId);

        targetConn.kick();

        logger.info("User kicked: operatorId={}, targetId={}, roomId={}, reason={}",
                operatorId, targetUserId, roomId, reason);
        return Result.ok(null);
    }

    public boolean isAuthenticated(SocketChannel channel) {
        Connection conn = connectionManager.getByChannel(channel);
        return conn != null && conn.isAuthed();
    }

    public boolean validateToken(String tokenStr) {
        if (tokenStr == null || tokenStr.isEmpty()) {
            return false;
        }
        String session = redisClient.get("session:" + tokenStr);
        return session != null && !session.isEmpty();
    }

    public static class LoginResult {
        private final long userId;
        private final boolean success;
        private final String token;
        private final String message;
        private final int role;

        public LoginResult(long userId, boolean success, String token, String message, int role) {
            this.userId = userId;
            this.success = success;
            this.token = token;
            this.message = message;
            this.role = role;
        }

        public long getUserId() { return userId; }
        public boolean isSuccess() { return success; }
        public String getToken() { return token; }
        public String getMessage() { return message; }
        public int getRole() { return role; }
    }
}
