package com.chatroom.client.model;

public class RoomInfo {
    private long roomId;
    private String roomName;
    private long hostUserId;
    private int state;
    private int onlineCount;

    public RoomInfo() {}

    public RoomInfo(long roomId, String roomName, long hostUserId, int state, int onlineCount) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.hostUserId = hostUserId;
        this.state = state;
        this.onlineCount = onlineCount;
    }

    public long getRoomId() { return roomId; }
    public void setRoomId(long roomId) { this.roomId = roomId; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public long getHostUserId() { return hostUserId; }
    public void setHostUserId(long hostUserId) { this.hostUserId = hostUserId; }
    public int getState() { return state; }
    public void setState(int state) { this.state = state; }
    public int getOnlineCount() { return onlineCount; }
    public void setOnlineCount(int onlineCount) { this.onlineCount = onlineCount; }

    public String getStateText() {
        switch (state) {
            case 0: return "Created";
            case 1: return "Ready";
            case 2: return "Live";
            case 3: return "Offline";
            case 4: return "Closed";
            default: return "Unknown";
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %d online", getStateText(), roomName, onlineCount);
    }
}
