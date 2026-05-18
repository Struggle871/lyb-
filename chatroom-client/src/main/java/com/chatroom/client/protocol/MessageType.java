package com.chatroom.client.protocol;

public enum MessageType {
    MSG_LOGIN(0x0001),
    MSG_LOGIN_RESP(0x0002),
    MSG_LOGOUT(0x0003),
    MSG_KICK(0x0004),
    MSG_DANMAKU(0x0010),
    MSG_GIFT(0x0011),
    MSG_JOIN_ROOM(0x0020),
    MSG_LEAVE_ROOM(0x0021),
    MSG_HEARTBEAT(0x0030),
    MSG_ROOM_CREATE(0x0040),
    MSG_ROOM_CLOSE(0x0041),
    MSG_ROOM_STATE_SYNC(0x0042),
    MSG_STREAM_START(0x0050),
    MSG_STREAM_STOP(0x0051),
    MSG_STREAM_FRAME(0x0052),
    MSG_ERROR(0x00FF),
    MSG_ACK(0x00FE);

    private final int code;

    MessageType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static MessageType fromCode(int code) {
        for (MessageType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
