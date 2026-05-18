package com.chatroom.util;

import java.util.UUID;

public class TokenUtil {
    private TokenUtil() {}

    public static String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String generateShortToken() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 32);
    }
}
