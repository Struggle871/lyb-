package com.chatroom.data.repository;

import com.chatroom.model.RoomMember;
import com.chatroom.data.mysql.DataSourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;

public class RoomMemberRepository {
    private static final Logger logger = LoggerFactory.getLogger(RoomMemberRepository.class);

    public boolean insertOrUpdate(RoomMember member) {
        String sql = "INSERT INTO room_members (room_id, user_id, member_role, join_time, leave_time) " +
                     "VALUES (?, ?, ?, NOW(), NULL) " +
                     "ON DUPLICATE KEY UPDATE member_role = VALUES(member_role), " +
                     "join_time = VALUES(join_time), leave_time = NULL";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, member.getRoomId());
            ps.setLong(2, member.getUserId());
            ps.setInt(3, member.getMemberRole());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to insert or update room member: roomId={}, userId={}",
                    member.getRoomId(), member.getUserId(), e);
            return false;
        }
    }

    public boolean updateLeaveTime(long roomId, long userId) {
        String sql = "UPDATE room_members SET leave_time = NOW() WHERE room_id = ? AND user_id = ? AND leave_time IS NULL";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to update leave time: roomId={}, userId={}", roomId, userId, e);
            return false;
        }
    }

    public RoomMember findByRoomAndUser(long roomId, long userId) {
        String sql = "SELECT id, room_id, user_id, member_role, join_time, leave_time FROM room_members WHERE room_id = ? AND user_id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RoomMember member = new RoomMember();
                    member.setId(rs.getLong("id"));
                    member.setRoomId(rs.getLong("room_id"));
                    member.setUserId(rs.getLong("user_id"));
                    member.setMemberRole(rs.getInt("member_role"));
                    member.setJoinTime(rs.getTimestamp("join_time").toLocalDateTime());
                    Timestamp leaveTs = rs.getTimestamp("leave_time");
                    if (leaveTs != null) {
                        member.setLeaveTime(leaveTs.toLocalDateTime());
                    }
                    return member;
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to find room member: roomId={}, userId={}", roomId, userId, e);
        }
        return null;
    }
}
