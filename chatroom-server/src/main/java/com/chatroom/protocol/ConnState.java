package com.chatroom.protocol;

public enum ConnState {
    UNAUTHED(0),
    AUTHED(1),
    KICKED(2);

    private final int code;

    ConnState(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
