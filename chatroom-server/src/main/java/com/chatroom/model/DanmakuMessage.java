package com.chatroom.model;

import java.time.LocalDateTime;

public class DanmakuMessage {
    private Long id;
    private Long roomId;
    private Long userId;
    private String content;
    private int contentStatus;
    private LocalDateTime sentAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public int getContentStatus() { return contentStatus; }
    public void setContentStatus(int contentStatus) { this.contentStatus = contentStatus; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
