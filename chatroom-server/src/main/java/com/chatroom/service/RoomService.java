package com.chatroom.service;

import com.chatroom.common.Constants;
import com.chatroom.common.ErrorCode;
import com.chatroom.common.Result;
import com.chatroom.data.redis.RedisClient;
import com.chatroom.data.repository.RoomMemberRepository;
import com.chatroom.data.repository.RoomRepository;
import com.chatroom.model.Room;
import com.chatroom.model.RoomMember;
import com.chatroom.net.Connection;
import com.chatroom.net.ConnectionManager;
import com.chatroom.service.broadcast.BroadcastService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.List;

public class RoomService {
    private static final Logger logger = LoggerFactory.getLogger(RoomService.class);

    private final RoomRepository roomRepository;
    private final RoomMemberRepository roomMemberRepository;
    private final ConnectionManager connectionManager;
    private final BroadcastService broadcastService;
    private final RedisClient redisClient;

    public RoomService(RoomRepository roomRepository, RoomMemberRepository roomMemberRepository,
                       ConnectionManager connectionManager, BroadcastService broadcastService,
                       RedisClient redisClient) {
        this.roomRepository = roomRepository;
        this.roomMemberRepository = roomMemberRepository;
        this.connectionManager = connectionManager;
        this.broadcastService = broadcastService;
        this.redisClient = redisClient;
    }

    public Result<Room> createRoom(long hostUserId, String roomName) {
        if (roomName == null || roomName.isEmpty()) {
            return Result.fail(ErrorCode.InvalidArgument, "Room name is required");
        }

        Room room = new Room();
        room.setRoomName(roomName);
        room.setHostUserId(hostUserId);
        room.setRoomState(RoomState.CREATED);

        long roomId = roomRepository.insert(room);
        if (roomId < 0) {
            return Result.fail(ErrorCode.DatabaseError, "Failed to create room");
        }

        room.setId(roomId);

        redisClient.hset("room:info:" + roomId, "room_name", roomName);
        redisClient.hset("room:info:" + roomId, "host_user_id", String.valueOf(hostUserId));
        redisClient.hset("room:info:" + roomId, "room_state", String.valueOf(RoomState.CREATED));
        redisClient.hset("room:info:" + roomId, "online_count", "0");

        logger.info("Room created: roomId={}, roomName={}, hostUserId={}", roomId, roomName, hostUserId);
        return Result.ok(room);
    }

    public Result<Void> startLive(long roomId, long userId) {
        Room room = roomRepository.findById(roomId);
        if (room == null) {
            return Result.fail(ErrorCode.NotFound, "Room not found");
        }

        if (room.getHostUserId() != userId) {
            return Result.fail(ErrorCode.PermissionDenied, "Only host can start live");
        }

        if (room.getRoomState() != RoomState.CREATED && room.getRoomState() != RoomState.READY) {
            return Result.fail(ErrorCode.InvalidArgument, "Room state not suitable for starting live");
        }

        roomRepository.updateState(roomId, RoomState.LIVE);
        redisClient.hset("room:info:" + roomId, "room_state", String.valueOf(RoomState.LIVE));

        logger.info("Room started live: roomId={}, hostUserId={}", roomId, userId);
        return Result.ok(null);
    }

    public Result<Void> stopLive(long roomId, long userId) {
        Room room = roomRepository.findById(roomId);
        if (room == null) {
            return Result.fail(ErrorCode.NotFound, "Room not found");
        }

        if (room.getHostUserId() != userId) {
            return Result.fail(ErrorCode.PermissionDenied, "Only host can stop live");
        }

        if (room.getRoomState() != RoomState.LIVE) {
            return Result.fail(ErrorCode.InvalidArgument, "Room is not in LIVE state");
        }

        roomRepository.updateState(roomId, RoomState.OFFLINE);
        redisClient.hset("room:info:" + roomId, "room_state", String.valueOf(RoomState.OFFLINE));

        logger.info("Room stopped live: roomId={}", roomId);
        return Result.ok(null);
    }

    public Result<Void> closeRoom(long roomId, long userId) {
        Room room = roomRepository.findById(roomId);
        if (room == null) {
            return Result.fail(ErrorCode.NotFound, "Room not found");
        }

        if (room.getHostUserId() != userId) {
            return Result.fail(ErrorCode.PermissionDenied, "Only host can close room");
        }

        if (room.getRoomState() == RoomState.CLOSED) {
            return Result.fail(ErrorCode.InvalidArgument, "Room is already closed");
        }

        roomRepository.updateState(roomId, RoomState.CLOSED);
        redisClient.hset("room:info:" + roomId, "room_state", String.valueOf(RoomState.CLOSED));

        redisClient.del("room:online:" + roomId);
        redisClient.del("room:recent_danmaku:" + roomId);

        logger.info("Room closed: roomId={}", roomId);
        return Result.ok(null);
    }

    public Result<Void> joinRoom(SocketChannel channel, long roomId, long userId) {
        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null || !conn.isAuthed()) {
            return Result.fail(ErrorCode.PermissionDenied, "Not authenticated");
        }

        Room room = roomRepository.findById(roomId);
        if (room == null) {
            return Result.fail(ErrorCode.NotFound, "Room not found");
        }

        if (room.getRoomState() == RoomState.CLOSED) {
            return Result.fail(ErrorCode.InvalidArgument, "Room is closed");
        }

        conn.setRoomId(roomId);

        connectionManager.addUserToRoom(roomId, userId);

        redisClient.hincrBy("room:info:" + roomId, "online_count", 1);

        RoomMember member = new RoomMember();
        member.setRoomId(roomId);
        member.setUserId(userId);
        member.setMemberRole(userId == room.getHostUserId() ? Constants.ROLE_HOST : Constants.ROLE_AUDIENCE);
        roomMemberRepository.insertOrUpdate(member);

        broadcastService.notifyRoomState(roomId, room.getRoomState(), room.getRoomName());

        logger.info("User joined room: roomId={}, userId={}", roomId, userId);
        return Result.ok(null);
    }

    public Result<Void> leaveRoom(SocketChannel channel, long roomId, long userId) {
        Connection conn = connectionManager.getByChannel(channel);
        if (conn == null) {
            return Result.fail(ErrorCode.NetworkError, "Connection not found");
        }

        connectionManager.removeUserFromRoom(roomId, userId);

        redisClient.hincrBy("room:info:" + roomId, "online_count", -1);

        roomMemberRepository.updateLeaveTime(roomId, userId);

        conn.setRoomId(0);

        broadcastService.notifyRoomState(roomId, 0, "");

        logger.info("User left room: roomId={}, userId={}", roomId, userId);
        return Result.ok(null);
    }

    public Result<RoomListResult> queryRoomList(Integer state, Long hostId, String keyword, int page, int pageSize) {
        List<Room> rooms = roomRepository.findRooms(state, hostId, keyword, page, pageSize);
        int total = roomRepository.countRooms(state, hostId, keyword);
        int totalPages = (int) Math.ceil((double) total / pageSize);

        List<RoomInfo> roomInfos = new ArrayList<>();
        for (Room room : rooms) {
            RoomInfo info = new RoomInfo();
            info.roomId = room.getId();
            info.roomName = room.getRoomName();
            info.hostUserId = room.getHostUserId();
            info.state = room.getRoomState();
            info.onlineCount = room.getOnlineCount();
            roomInfos.add(info);
        }

        return Result.ok(new RoomListResult(total, page, pageSize, totalPages, roomInfos));
    }

    public boolean isValidStateTransition(int currentState, int targetState) {
        switch (currentState) {
            case RoomState.CREATED:
                return targetState == RoomState.READY || targetState == RoomState.CLOSED;
            case RoomState.READY:
                return targetState == RoomState.LIVE || targetState == RoomState.CLOSED;
            case RoomState.LIVE:
                return targetState == RoomState.OFFLINE;
            case RoomState.OFFLINE:
                return targetState == RoomState.CLOSED;
            default:
                return false;
        }
    }

    public static class RoomState {
        public static final int CREATED = 0;
        public static final int READY = 1;
        public static final int LIVE = 2;
        public static final int OFFLINE = 3;
        public static final int CLOSED = 4;
    }

    public static class RoomInfo {
        public long roomId;
        public String roomName;
        public long hostUserId;
        public int state;
        public int onlineCount;
    }

    public static class RoomListResult {
        private final int total;
        private final int page;
        private final int pageSize;
        private final int totalPages;
        private final List<RoomInfo> rooms;

        public RoomListResult(int total, int page, int pageSize, int totalPages, List<RoomInfo> rooms) {
            this.total = total;
            this.page = page;
            this.pageSize = pageSize;
            this.totalPages = totalPages;
            this.rooms = rooms;
        }

        public int getTotal() { return total; }
        public int getPage() { return page; }
        public int getPageSize() { return pageSize; }
        public int getTotalPages() { return totalPages; }
        public List<RoomInfo> getRooms() { return rooms; }
    }
}
