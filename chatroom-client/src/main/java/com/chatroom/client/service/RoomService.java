package com.chatroom.client.service;

import com.chatroom.client.model.RoomInfo;
import com.chatroom.client.net.TcpConnector;
import com.chatroom.client.protocol.MessageCodec;
import com.chatroom.client.protocol.MessageType;
import com.chatroom.client.session.ClientSession;

import java.nio.charset.StandardCharsets;

public class RoomService {
    private final ClientSession session;
    private final TcpConnector connector;

    public RoomService(ClientSession session, TcpConnector connector) {
        this.session = session;
        this.connector = connector;
    }

    public boolean joinRoom(long roomId) {
        byte[] body = String.valueOf(roomId).getBytes(StandardCharsets.UTF_8);
        return connector.send(MessageType.MSG_JOIN_ROOM, roomId, body);
    }

    public boolean leaveRoom() {
        long roomId = session.getCurrentRoomId();
        byte[] body = String.valueOf(session.getUserId()).getBytes(StandardCharsets.UTF_8);
        return connector.send(MessageType.MSG_LEAVE_ROOM, roomId, body);
    }

    public boolean createRoom(String roomName) {
        byte[] body = roomName.getBytes(StandardCharsets.UTF_8);
        return connector.send(MessageType.MSG_ROOM_CREATE, 0, body);
    }

    public boolean closeRoom(long roomId) {
        byte[] body = String.valueOf(session.getUserId()).getBytes(StandardCharsets.UTF_8);
        return connector.send(MessageType.MSG_ROOM_CLOSE, roomId, body);
    }
}
