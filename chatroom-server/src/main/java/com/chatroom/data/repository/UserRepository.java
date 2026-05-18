package com.chatroom.data.repository;

import com.chatroom.data.mysql.DataSourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserRepository {
    private static final Logger logger = LoggerFactory.getLogger(UserRepository.class);

    public UserAuthInfo findByUserName(String userName) {
        String sql = "SELECT id, user_name, password_hash, role, status FROM users WHERE user_name = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UserAuthInfo info = new UserAuthInfo();
                    info.id = rs.getLong("id");
                    info.userName = rs.getString("user_name");
                    info.passwordHash = rs.getString("password_hash");
                    info.role = rs.getInt("role");
                    info.status = rs.getInt("status");
                    return info;
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to find user by name: {}", userName, e);
        }
        return null;
    }

    public boolean updateLoginTime(long userId) {
        String sql = "UPDATE users SET updated_at = NOW() WHERE id = ?";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to update login time for user: {}", userId, e);
            return false;
        }
    }

    public static class UserAuthInfo {
        public long id;
        public String userName;
        public String passwordHash;
        public int role;
        public int status;
    }
}
