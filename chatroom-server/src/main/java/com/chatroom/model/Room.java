package com.chatroom.model;

import java.time.LocalDateTime;

public class Room {
    private Long id;
    private String roomName;
    private Long hostUserId;
    private String coverUrl;
    private int roomState;
    private int onlineCount;
    private long danmakuCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public Long getHostUserId() { return hostUserId; }
    public void setHostUserId(Long hostUserId) { this.hostUserId = hostUserId; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public int getRoomState() { return roomState; }
    public void setRoomState(int roomState) { this.roomState = roomState; }

    public int getOnlineCount() { return onlineCount; }
    public void setOnlineCount(int onlineCount) { this.onlineCount = onlineCount; }

    public long getDanmakuCount() { return danmakuCount; }
    public void setDanmakuCount(long danmakuCount) { this.danmakuCount = danmakuCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
