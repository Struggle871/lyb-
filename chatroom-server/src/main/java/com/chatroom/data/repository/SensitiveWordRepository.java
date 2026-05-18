package com.chatroom.data.repository;

import com.chatroom.data.mysql.DataSourceManager;
import com.chatroom.model.SensitiveWord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SensitiveWordRepository {
    private static final Logger logger = LoggerFactory.getLogger(SensitiveWordRepository.class);

    public List<SensitiveWord> loadAll() {
        String sql = "SELECT id, word, level, status, created_at, updated_at FROM sensitive_words WHERE status = 1";
        List<SensitiveWord> list = new ArrayList<>();
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SensitiveWord sw = new SensitiveWord();
                sw.setId(rs.getLong("id"));
                sw.setWord(rs.getString("word"));
                sw.setLevel(rs.getInt("level"));
                sw.setStatus(rs.getInt("status"));
                sw.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                sw.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                list.add(sw);
            }
        } catch (SQLException e) {
            logger.error("Failed to load sensitive words", e);
        }
        return list;
    }

    public List<SensitiveWord> loadIncremental(LocalDateTime since) {
        String sql = "SELECT id, word, level, status, created_at, updated_at FROM sensitive_words WHERE updated_at > ?";
        List<SensitiveWord> list = new ArrayList<>();
        try (Connection conn = DataSourceManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(since));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SensitiveWord sw = new SensitiveWord();
                    sw.setId(rs.getLong("id"));
                    sw.setWord(rs.getString("word"));
                    sw.setLevel(rs.getInt("level"));
                    sw.setStatus(rs.getInt("status"));
                    sw.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    sw.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    list.add(sw);
                }
            }
        } catch (SQLException e) {
            logger.error("Failed to load incremental sensitive words", e);
        }
        return list;
    }
}
