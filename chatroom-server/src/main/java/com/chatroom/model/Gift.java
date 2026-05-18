package com.chatroom.model;

import java.time.LocalDateTime;

public class Gift {
    private Long id;
    private Long roomId;
    private Long userId;
    private String giftName;
    private int giftCount;
    private int giftValue;
    private LocalDateTime sentAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getGiftName() { return giftName; }
    public void setGiftName(String giftName) { this.giftName = giftName; }

    public int getGiftCount() { return giftCount; }
    public void setGiftCount(int giftCount) { this.giftCount = giftCount; }

    public int getGiftValue() { return giftValue; }
    public void setGiftValue(int giftValue) { this.giftValue = giftValue; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
