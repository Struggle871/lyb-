package com.chatroom.client.session;

public class ClientSession {

    public enum State {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        LOGGED_IN
    }

    private State state;
    private long userId;
    private String token;
    private String userName;
    private int role;
    private long currentRoomId;
    private long seq;

    public ClientSession() {
        this.state = State.DISCONNECTED;
        this.userId = 0;
        this.token = null;
        this.userName = "";
        this.role = 0;
        this.currentRoomId = 0;
        this.seq = 0;
    }

    public State getState() { return state; }
    public void setState(State state) { this.state = state; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public int getRole() { return role; }
    public void setRole(int role) { this.role = role; }

    public long getCurrentRoomId() { return currentRoomId; }
    public void setCurrentRoomId(long currentRoomId) { this.currentRoomId = currentRoomId; }

    public synchronized long nextSeq() {
        return ++seq;
    }

    public boolean isLoggedIn() {
        return state == State.LOGGED_IN;
    }

    public void loggedIn(long userId, String token, int role) {
        this.userId = userId;
        this.token = token;
        this.role = role;
        this.state = State.LOGGED_IN;
    }

    public void logout() {
        this.userId = 0;
        this.token = null;
        this.role = 0;
        this.currentRoomId = 0;
        this.state = State.CONNECTED;
    }

    public void disconnect() {
        this.state = State.DISCONNECTED;
    }

    public void clear() {
        this.userId = 0;
        this.token = null;
        this.userName = "";
        this.role = 0;
        this.currentRoomId = 0;
        this.state = State.DISCONNECTED;
    }
}
