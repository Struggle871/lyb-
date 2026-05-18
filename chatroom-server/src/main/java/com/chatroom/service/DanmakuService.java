package com.chatroom.service;

import com.chatroom.common.Constants;
import com.chatroom.common.ErrorCode;
import com.chatroom.common.Result;
import com.chatroom.data.redis.RedisClient;
import com.chatroom.data.repository.RoomRepository;
import com.chatroom.filter.SensitiveFilter;
import com.chatroom.model.DanmakuMessage;
import com.chatroom.net.Connection;
import com.chatroom.net.ConnectionManager;
import com.chatroom.protocol.MessageType;
import com.chatroom.service.broadcast.BroadcastService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.channels.SocketChannel;

public class DanmakuService {
    private static final Logger logger = LoggerFactory.getLogger(DanmakuService.class);

    private final ConnectionManager connectionManager;
    private final BroadcastService broadcastService;
    private final SensitiveFilter sensitiveFilter;
    private final RedisClient redisClient;

    public DanmakuService(ConnectionManager connectionManager, BroadcastService broadcastService,
                          SensitiveFilter sensitiveFilter, RedisClient redisClient) {
        this.connectionManager = connectionManager;
        this.broadcastService = broadcastService;
        this.sensitiveFilter = sensitiveFilter;
        this.redisClient = redisClient;
    }

    public Result<Void> processDanmaku(SocketChannel channel, long roomId, long userId, String userName, String content) {
        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null || !conn.isAuthed()) {
            return Result.fail(ErrorCode.PermissionDenied, "Not authenticated");
        }

        if (conn.getRoomId() != roomId) {
            return Result.fail(ErrorCode.PermissionDenied, "Not in this room");
        }

        if (content == null || content.isEmpty()) {
            return Result.fail(ErrorCode.InvalidArgument, "Content is empty");
        }

        if (content.length() > Constants.MAX_CONTENT_LENGTH) {
            return Result.fail(ErrorCode.InvalidArgument, "Content too long");
        }

        if (!checkDanmakuRateLimit(userId, roomId)) {
            return Result.fail(ErrorCode.RateLimited, "Sending too fast, please slow down");
        }

        SensitiveFilter.FilterResult filterResult = sensitiveFilter.filterText(content);
        if (filterResult.isBlocked()) {
            logger.warn("Danmaku blocked by filter: userId={}, roomId={}", userId, roomId);
            return Result.fail(ErrorCode.PermissionDenied, "Content contains prohibited words");
        }

        String filteredContent = filterResult.getText();

        long sentAt = System.currentTimeMillis();
        broadcastService.broadcastDanmaku(roomId, userId, userName, filteredContent, sentAt);

        DanmakuMessage msg = new DanmakuMessage();
        msg.setRoomId(roomId);
        msg.setUserId(userId);
        msg.setContent(filteredContent);
        msg.setContentStatus(1);

        saveToRedisCache(roomId, filteredContent);
        broadcastService.broadcastDanmaku(roomId, userId, userName, filteredContent, sentAt);

        logger.debug("Danmaku processed: userId={}, roomId={}, length={}", userId, roomId, content.length());
        return Result.ok(null);
    }

    private boolean checkDanmakuRateLimit(long userId, long roomId) {
        String userKey = "limit:danmaku:user:" + userId;
        String userCount = redisClient.get(userKey);
        if (userCount != null && Long.parseLong(userCount) >= Constants.DANMAKU_PER_USER_PER_SECOND) {
            return false;
        }
        redisClient.incr(userKey);
        if (redisClient.ttl(userKey) <= 0) {
            redisClient.expire(userKey, 1);
        }

        String roomKey = "limit:danmaku:room:" + roomId;
        String roomCount = redisClient.get(roomKey);
        if (roomCount != null && Long.parseLong(roomCount) >= Constants.DANMAKU_PER_ROOM_PER_SECOND) {
            return false;
        }
        redisClient.incr(roomKey);
        if (redisClient.ttl(roomKey) <= 0) {
            redisClient.expire(roomKey, 1);
        }

        return true;
    }

    private void saveToRedisCache(long roomId, String content) {
        String key = "room:recent_danmaku:" + roomId;
        redisClient.lpush(key, content);
        redisClient.ltrim(key, 0, 49);
        redisClient.expire(key, 3600);
    }

    public void saveDanmaku(DanmakuMessage msg) {
    }

    public Result<Void> handleDanmaku(SocketChannel channel, long roomId, long userId, String content) {
        return processDanmaku(channel, roomId, userId, "", content);
    }
}
