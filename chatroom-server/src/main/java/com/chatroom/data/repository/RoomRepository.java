package com.chatroom.data.repository;

import com.chatroom.data.mysql.DataSourceManager;
import com.chatroom.model.Room;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomRepository {
    private static final Logger logger = LoggerFactory.getLogger(RoomRepository.class);

    public long insert(Room room) {
        String sql = "INSERT INTO rooms (room_name, host_user_id, cover_url, room_state) VALUES (?, ?, ?, ?)";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, room.getRoomName());
            ps.setLong(2, room.getHostUserId());
            ps.setString(3, room.getCoverUrl() != null ? room.getCoverUrl() : "");
            ps.setInt(4, room.getRoomState());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to insert room", e);
        }
        return -1;
    }

    public boolean updateState(long roomId, int newState) {
        String sql = "UPDATE rooms SET room_state = ? WHERE id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newState);
            ps.setLong(2, roomId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to update room state: roomId={}, state={}", roomId, newState, e);
            return false;
        }
    }

    public boolean updateOnlineCount(long roomId, int onlineCount) {
        String sql = "UPDATE rooms SET online_count = ? WHERE id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, onlineCount);
            ps.setLong(2, roomId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to update online count: roomId={}", roomId, e);
            return false;
        }
    }

    public boolean incrementDanmakuCount(long roomId, long delta) {
        String sql = "UPDATE rooms SET danmaku_count = danmaku_count + ? WHERE id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, delta);
            ps.setLong(2, roomId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to increment danmaku count: roomId={}", roomId, e);
            return false;
        }
    }

    public Room findById(long roomId) {
        String sql = "SELECT id, room_name, host_user_id, cover_url, room_state, online_count, danmaku_count, created_at, updated_at FROM rooms WHERE id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRoom(rs);
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to find room by id: {}", roomId, e);
        }
        return null;
    }

    public List<Room> findRooms(Integer state, Long hostId, String keyword, int page, int pageSize) {
        StringBuilder sqlBuilder = new StringBuilder("SELECT id, room_name, host_user_id, cover_url, room_state, online_count, danmaku_count, created_at, updated_at FROM rooms WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (state != null) {
            sqlBuilder.append(" AND room_state = ?");
            params.add(state);
        }
        if (hostId != null) {
            sqlBuilder.append(" AND host_user_id = ?");
            params.add(hostId);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sqlBuilder.append(" AND room_name LIKE ?");
            params.add("%" + keyword + "%");
        }

        sqlBuilder.append(" ORDER BY online_count DESC, created_at DESC");
        sqlBuilder.append(" LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Room> rooms = new ArrayList<>();
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlBuilder.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rooms.add(mapRoom(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to query rooms", e);
        }
        return rooms;
    }

    public int countRooms(Integer state, Long hostId, String keyword) {
        StringBuilder sqlBuilder = new StringBuilder("SELECT COUNT(*) FROM rooms WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (state != null) {
            sqlBuilder.append(" AND room_state = ?");
            params.add(state);
        }
        if (hostId != null) {
            sqlBuilder.append(" AND host_user_id = ?");
            params.add(hostId);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sqlBuilder.append(" AND room_name LIKE ?");
            params.add("%" + keyword + "%");
        }

        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlBuilder.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to count rooms", e);
        }
        return 0;
    }

    private Room mapRoom(ResultSet rs) throws SQLException {
        Room room = new Room();
        room.setId(rs.getLong("id"));
        room.setRoomName(rs.getString("room_name"));
        room.setHostUserId(rs.getLong("host_user_id"));
        room.setCoverUrl(rs.getString("cover_url"));
        room.setRoomState(rs.getInt("room_state"));
        room.setOnlineCount(rs.getInt("online_count"));
        room.setDanmakuCount(rs.getLong("danmaku_count"));
        room.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        room.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return room;
    }
}
