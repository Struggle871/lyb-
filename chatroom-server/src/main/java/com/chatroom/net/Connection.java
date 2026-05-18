package com.chatroom.net;

import com.chatroom.protocol.ConnState;

import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

public class Connection {

    private final SocketChannel channel;
    private long userId;
    private String token;
    private ConnState state;
    private long roomId;
    private long lastHeartbeat;
    private long connectTime;
    private final ByteBuffer readBuffer;

    public Connection(SocketChannel channel) {
        this.channel = channel;
        this.userId = 0;
        this.token = null;
        this.state = ConnState.UNAUTHED;
        this.roomId = 0;
        this.lastHeartbeat = System.currentTimeMillis();
        this.connectTime = System.currentTimeMillis();
        this.readBuffer = ByteBuffer.allocate(65536);
    }

    public SocketChannel getChannel() { return channel; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public ConnState getState() { return state; }
    public void setState(ConnState state) { this.state = state; }

    public long getRoomId() { return roomId; }
    public void setRoomId(long roomId) { this.roomId = roomId; }

    public long getLastHeartbeat() { return lastHeartbeat; }
    public void updateHeartbeat() { this.lastHeartbeat = System.currentTimeMillis(); }

    public long getConnectTime() { return connectTime; }

    public ByteBuffer getReadBuffer() { return readBuffer; }

    public boolean isAuthed() { return state == ConnState.AUTHED; }

    public void setAuth(long userId, String token, int role) {
        this.userId = userId;
        this.token = token;
        this.state = ConnState.AUTHED;
    }

    public void kick() {
        this.state = ConnState.KICKED;
    }

    public void reset() {
        this.userId = 0;
        this.token = null;
        this.state = ConnState.UNAUTHED;
        this.roomId = 0;
        this.lastHeartbeat = System.currentTimeMillis();
        this.readBuffer.clear();
    }
}
