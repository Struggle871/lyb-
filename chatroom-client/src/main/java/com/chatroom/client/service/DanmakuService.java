package com.chatroom.client.service;

import com.chatroom.client.net.TcpConnector;
import com.chatroom.client.protocol.MessageCodec;
import com.chatroom.client.protocol.MessageType;
import com.chatroom.client.session.ClientSession;

import java.nio.charset.StandardCharsets;

public class DanmakuService {
    private final ClientSession session;
    private final TcpConnector connector;

    public DanmakuService(ClientSession session, TcpConnector connector) {
        this.session = session;
        this.connector = connector;
    }

    public boolean sendDanmaku(String content) {
        long roomId = session.getCurrentRoomId();
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        return connector.send(MessageType.MSG_DANMAKU, roomId, body);
    }
}
