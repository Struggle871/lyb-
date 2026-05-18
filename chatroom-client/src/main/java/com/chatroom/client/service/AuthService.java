package com.chatroom.client.service;

import com.chatroom.client.net.TcpConnector;
import com.chatroom.client.protocol.MessageCodec;
import com.chatroom.client.protocol.MessageHeader;
import com.chatroom.client.protocol.MessageType;
import com.chatroom.client.session.ClientSession;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class AuthService {
    private final ClientSession session;
    private final TcpConnector connector;

    public AuthService(ClientSession session, TcpConnector connector) {
        this.session = session;
        this.connector = connector;
    }

    public boolean login(String userName, String passwordHash) {
        String body = userName + ":" + passwordHash;
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        boolean sent = connector.send(MessageType.MSG_LOGIN, 0, bodyBytes);
        if (sent) {
            session.setUserName(userName);
            session.setState(ClientSession.State.CONNECTED);
        }
        return sent;
    }

    public boolean handleLoginResponse(byte[] body, Consumer<String> onSuccess, Consumer<String> onError) {
        String bodyStr = new String(body, StandardCharsets.UTF_8);
        String[] parts = bodyStr.split(":", 3);
        if (parts.length >= 3) {
            try {
                long userId = Long.parseLong(parts[0]);
                String token = parts[1];
                int role = Integer.parseInt(parts[2]);
                session.loggedIn(userId, token, role);
                if (onSuccess != null) {
                    onSuccess.accept("Login success: userId=" + userId + ", role=" + role);
                }
                return true;
            } catch (NumberFormatException e) {
                if (onError != null) {
                    onError.accept("Invalid login response");
                }
            }
        }
        return false;
    }

    public void handleError(String msg, Consumer<String> onError) {
        if (onError != null) {
            onError.accept("Server error: " + msg);
        }
    }

    public void logout() {
        connector.send(MessageType.MSG_LOGOUT, 0, new byte[0]);
        session.logout();
    }
}
