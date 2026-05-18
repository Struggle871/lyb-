package com.chatroom.common;

public final class Constants {
    private Constants() {}

    public static final int MAGIC_NUMBER = 0xCAFE;
    public static final short PROTOCOL_VERSION = 1;
    public static final int HEADER_LENGTH = 48;
    public static final int LENGTH_FIELD_SIZE = 4;

    public static final int MAX_BODY_LENGTH = 262144;
    public static final int MAX_BUFFER_SIZE = 1048576;
    public static final int MAX_CONTENT_LENGTH = 512;

    public static final int HEARTBEAT_INTERVAL_SECONDS = 10;
    public static final int SERVER_TIMEOUT_SECONDS = 30;
    public static final int LOGIN_TIMEOUT_SECONDS = 30;

    public static final int DANMAKU_PER_USER_PER_SECOND = 1;
    public static final int DANMAKU_PER_ROOM_PER_SECOND = 100;

    public static final long USER_ID_NULL = 0;
    public static final long ROOM_ID_NULL = 0;

    public static final int TOKEN_BYTE_LENGTH = 16;

    public static final int ROLE_GUEST = 0;
    public static final int ROLE_AUDIENCE = 1;
    public static final int ROLE_ADMIN = 2;
    public static final int ROLE_HOST = 3;

    public static final int SENSITIVE_LEVEL_LOW = 1;
    public static final int SENSITIVE_LEVEL_MEDIUM = 2;
    public static final int SENSITIVE_LEVEL_HIGH = 3;
}
