package com.chatroom.data.repository;

import com.chatroom.data.mysql.DataSourceManager;
import com.chatroom.model.Gift;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class GiftRepository {
    private static final Logger logger = LoggerFactory.getLogger(GiftRepository.class);

    public boolean insert(Gift gift) {
        String sql = "INSERT INTO gifts (room_id, user_id, gift_name, gift_count, gift_value) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, gift.getRoomId());
            ps.setLong(2, gift.getUserId());
            ps.setString(3, gift.getGiftName());
            ps.setInt(4, gift.getGiftCount());
            ps.setInt(5, gift.getGiftValue());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("Failed to insert gift", e);
            return false;
        }
    }
}
