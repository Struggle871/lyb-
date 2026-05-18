package com.chatroom.data.repository;

import com.chatroom.data.mysql.DataSourceManager;
import com.chatroom.model.DanmakuMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DanmakuRepository {
    private static final Logger logger = LoggerFactory.getLogger(DanmakuRepository.class);

    public boolean insertBatch(List<DanmakuMessage> messages) {
        String sql = "INSERT INTO danmaku_messages (room_id, user_id, content, content_status, sent_at) VALUES (?, ?, ?, ?, NOW())";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (DanmakuMessage msg : messages) {
                ps.setLong(1, msg.getRoomId());
                ps.setLong(2, msg.getUserId());
                ps.setString(3, msg.getContent());
                ps.setInt(4, msg.getContentStatus());
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
            return true;
        } catch (SQLException e) {
            logger.error("Failed to batch insert danmaku messages", e);
            return false;
        }
    }

    public boolean insert(DanmakuMessage msg) {
        String sql = "INSERT INTO danmaku_messages (room_id, user_id, content, content_status) VALUES (?, ?, ?, ?)";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, msg.getRoomId());
            ps.setLong(2, msg.getUserId());
            ps.setString(3, msg.getContent());
            ps.setInt(4, msg.getContentStatus());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to insert danmaku message", e);
            return false;
        }
    }

    public List<DanmakuMessage> findByRoom(long roomId, int limit, int offset) {
        String sql = "SELECT id, room_id, user_id, content, content_status, sent_at FROM danmaku_messages WHERE room_id = ? ORDER BY sent_at DESC LIMIT ? OFFSET ?";
        List<DanmakuMessage> list = new ArrayList<>();
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DanmakuMessage msg = new DanmakuMessage();
                    msg.setId(rs.getLong("id"));
                    msg.setRoomId(rs.getLong("room_id"));
                    msg.setUserId(rs.getLong("user_id"));
                    msg.setContent(rs.getString("content"));
                    msg.setContentStatus(rs.getInt("content_status"));
                    msg.setSentAt(rs.getTimestamp("sent_at").toLocalDateTime());
                    list.add(msg);
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to find danmaku by room: {}", roomId, e);
        }
        return list;
    }
}
