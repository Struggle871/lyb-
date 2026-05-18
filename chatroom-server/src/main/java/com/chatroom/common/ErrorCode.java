package com.chatroom.common;

public enum ErrorCode {
    Success(0),
    InvalidArgument(1),
    ProtocolError(2),
    NetworkError(3),
    DatabaseError(4),
    NotFound(5),
    PermissionDenied(6),
    RateLimited(7),
    InternalError(8);

    private final int code;

    ErrorCode(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static ErrorCode fromCode(int code) {
        for (ErrorCode ec : values()) {
            if (ec.code == code) {
                return ec;
            }
        }
        return InternalError;
    }
}
