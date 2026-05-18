package com.chatroom.common;

public class Result<T> {
    private final ErrorCode code;
    private final T value;
    private final String message;

    private Result(ErrorCode code, T value, String message) {
        this.code = code;
        this.value = value;
        this.message = message;
    }

    public static <T> Result<T> ok(T value) {
        return new Result<>(ErrorCode.Success, value, "");
    }

    public static <T> Result<T> fail(ErrorCode code, String message) {
        return new Result<>(code, null, message);
    }

    public boolean isOk() {
        return code == ErrorCode.Success;
    }

    public T getValue() {
        return value;
    }

    public ErrorCode getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
