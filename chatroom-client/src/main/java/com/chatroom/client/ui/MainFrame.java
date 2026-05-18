package com.chatroom.client.ui;

import com.chatroom.client.model.RoomInfo;
import com.chatroom.client.net.TcpConnector;
import com.chatroom.client.protocol.MessageCodec;
import com.chatroom.client.protocol.MessageHeader;
import com.chatroom.client.protocol.MessageType;
import com.chatroom.client.service.AuthService;
import com.chatroom.client.service.DanmakuService;
import com.chatroom.client.service.RoomService;
import com.chatroom.client.session.ClientSession;
import com.chatroom.client.stream.WebcamStreamer;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MainFrame extends JFrame {
    private final ClientSession session;
    private final TcpConnector connector;
    private final AuthService authService;
    private final RoomService roomService;
    private final DanmakuService danmakuService;
    private final WebcamStreamer streamer;
    private String pendingRoomName;

    private final LoginPanel loginPanel;
    private final RoomListPanel roomListPanel;
    private final RoomPanel roomPanel;
    private final JTabbedPane tabbedPane;
    private final ScheduledExecutorService heartbeatScheduler;

    public MainFrame() {
        setTitle("ChatRoom Client - Live Danmaku");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        session = new ClientSession();
        connector = new TcpConnector("127.0.0.1", 8899);
        authService = new AuthService(session, connector);
        roomService = new RoomService(session, connector);
        danmakuService = new DanmakuService(session, connector);
        streamer = new WebcamStreamer();

        loginPanel = new LoginPanel();
        roomListPanel = new RoomListPanel();
        roomPanel = new RoomPanel();

        tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Login", loginPanel);
        tabbedPane.addTab("Rooms", roomListPanel);
        tabbedPane.addTab("Chat", roomPanel);

        add(tabbedPane, BorderLayout.CENTER);

        heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();

        setupListeners();
        setupStreamer();
        loadTestRooms();
    }

    private void setupListeners() {
        loginPanel.getLoginButton().addActionListener(e -> handleLogin());

        roomListPanel.getJoinButton().addActionListener(e -> handleJoinRoom());
        roomListPanel.getCreateButton().addActionListener(e -> handleCreateRoom());

        roomPanel.getSendButton().addActionListener(e -> handleSendDanmaku());
        roomPanel.getInputField().addActionListener(e -> handleSendDanmaku());
        roomPanel.getLeaveButton().addActionListener(e -> handleLeaveRoom());
        roomPanel.getCloseButton().addActionListener(e -> handleCloseRoom());
        roomPanel.getStreamButton().addActionListener(e -> handleToggleStream());

        connector.setConnectCallback(connected -> {
            SwingUtilities.invokeLater(() -> {
                String status = connected ? "Connected to server" : "Disconnected";
                loginPanel.getStatusLabel().setText(status);
                if (connected) {
                    startHeartbeat();
                }
            });
        });

        connector.setErrorCallback(error -> {
            SwingUtilities.invokeLater(() -> {
                loginPanel.getStatusLabel().setText("Error: " + error.getMessage());
            });
        });

        startMessagePolling();
    }

    private void setupStreamer() {
        streamer.setCompressionQuality(0.4f);
        streamer.setResolution(640, 480);
        streamer.setFrameCallback(frameBytes -> {
            if (session.getCurrentRoomId() != 0) {
                connector.send(MessageType.MSG_STREAM_FRAME,
                        session.getCurrentRoomId(), frameBytes);
            }
        });
        streamer.setDiagnosticCallback(msg -> {
            SwingUtilities.invokeLater(() -> {
                roomPanel.appendDanmaku("[Camera] " + msg);
            });
        });
    }

    private void handleToggleStream() {
        if (!session.isLoggedIn()) {
            JOptionPane.showMessageDialog(this, "Please login first");
            return;
        }
        if (session.getCurrentRoomId() == 0) {
            JOptionPane.showMessageDialog(this, "Join a room first");
            return;
        }
        if (streamer.isStreaming()) {
            stopStream();
        } else {
            startStream();
        }
    }

    private void startStream() {
        boolean ok = streamer.start(0);
        if (ok) {
            connector.send(MessageType.MSG_STREAM_START,
                    session.getCurrentRoomId(),
                    String.valueOf(session.getUserId()).getBytes(StandardCharsets.UTF_8));
            roomPanel.getVideoPanel().setStreamStarted();
            roomPanel.getStreamButton().setText("Stop Stream");
            roomPanel.appendDanmaku("[System] Stream started");
        } else {
            JOptionPane.showMessageDialog(this,
                    "Failed to start camera.\nMake sure a camera is connected.\n\n" +
                    "If no camera is available, the stream will not work.",
                    "Camera Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void stopStream() {
        streamer.stop();
        connector.send(MessageType.MSG_STREAM_STOP,
                session.getCurrentRoomId(), new byte[0]);
        roomPanel.getVideoPanel().setStreamStopped();
        roomPanel.getStreamButton().setText("Start Stream");
        roomPanel.appendDanmaku("[System] Stream stopped");
    }

    private void handleLogin() {
        String userName = loginPanel.getUserField().getText().trim();
        String password = new String(loginPanel.getPassField().getPassword());

        if (userName.isEmpty() || password.isEmpty()) {
            loginPanel.getStatusLabel().setText("Username and password required");
            return;
        }

        if (!connector.isConnected()) {
            boolean ok = connector.connect();
            if (!ok) {
                loginPanel.getStatusLabel().setText("Failed to connect to server");
                return;
            }
        }

        String passwordHash = sha256(password);
        loginPanel.getStatusLabel().setText("Logging in...");
        authService.login(userName, passwordHash);
    }

    private void handleJoinRoom() {
        RoomInfo selectedRoom = roomListPanel.getRoomList().getSelectedValue();
        if (selectedRoom == null) {
            JOptionPane.showMessageDialog(this, "Select a room first");
            return;
        }
        if (selectedRoom.getRoomId() == 0) {
            JOptionPane.showMessageDialog(this, "This is a placeholder entry. Create a real room first using the input box below.");
            return;
        }
        if (!connector.isConnected()) {
            JOptionPane.showMessageDialog(this, "Not connected to server");
            return;
        }
        if (!session.isLoggedIn()) {
            JOptionPane.showMessageDialog(this, "Please login first");
            return;
        }
        boolean sent = roomService.joinRoom(selectedRoom.getRoomId());
        if (!sent) {
            JOptionPane.showMessageDialog(this, "Failed to send join request");
            return;
        }
        roomPanel.setRoomInfo("Joining Room #" + selectedRoom.getRoomId() + "...");
    }

    private void handleCreateRoom() {
        String roomName = roomListPanel.getRoomNameField().getText().trim();
        if (roomName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter room name");
            return;
        }
        if (!session.isLoggedIn()) {
            JOptionPane.showMessageDialog(this, "Please login first");
            return;
        }
        this.pendingRoomName = roomName;
        roomListPanel.getRoomNameField().setText("");
        roomService.createRoom(roomName);
    }

    private void handleSendDanmaku() {
        if (!session.isLoggedIn()) {
            roomPanel.appendDanmaku("[System] Please login first");
            return;
        }
        if (session.getCurrentRoomId() == 0) {
            roomPanel.appendDanmaku("[System] Not in a room");
            return;
        }
        String content = roomPanel.getInputField().getText().trim();
        if (content.isEmpty()) {
            return;
        }
        roomPanel.getInputField().setText("");
        boolean sent = danmakuService.sendDanmaku(content);
        if (sent) {
            roomPanel.appendDanmaku("[You] " + content);
        } else {
            roomPanel.appendDanmaku("[System] Failed to send");
        }
    }

    private void handleLeaveRoom() {
        if (streamer.isStreaming()) {
            stopStream();
        }
        if (session.getCurrentRoomId() != 0) {
            roomService.leaveRoom();
        }
    }

    private void handleCloseRoom() {
        long roomId = session.getCurrentRoomId();
        if (roomId == 0) {
            JOptionPane.showMessageDialog(this, "Not in a room");
            return;
        }
        if (streamer.isStreaming()) {
            stopStream();
        }
        roomService.closeRoom(roomId);
    }

    private void startMessagePolling() {
        Thread pollThread = new Thread(() -> {
            while (true) {
                try {
                    MessageCodec.DecodedMessage msg = connector.pollMessage();
                    if (msg == null) {
                        Thread.sleep(50);
                        continue;
                    }
                    processMessage(msg.getHeader(), msg.getBody());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "msg-poller");
        pollThread.setDaemon(true);
        pollThread.start();
    }

    private void processMessage(MessageHeader header, byte[] body) {
        MessageType msgType = MessageType.fromCode(header.getMsgType());
        if (msgType == null) {
            return;
        }

        String bodyStr = body != null ? new String(body, StandardCharsets.UTF_8) : "";

        switch (msgType) {
            case MSG_LOGIN_RESP:
                authService.handleLoginResponse(body,
                        msg -> SwingUtilities.invokeLater(() -> {
                            loginPanel.getStatusLabel().setText(msg);
                            tabbedPane.setSelectedIndex(1);
                        }),
                        err -> SwingUtilities.invokeLater(() ->
                                loginPanel.getStatusLabel().setText(err)));
                break;

            case MSG_DANMAKU:
                long senderId = header.getUserId();
                String displayName = senderId == session.getUserId() ? "You" : "User" + senderId;
                roomPanel.appendDanmaku("[" + displayName + "] " + bodyStr);
                break;

            case MSG_ROOM_CREATE:
                try {
                    long newRoomId = Long.parseLong(bodyStr);
                    String roomLabel = pendingRoomName != null ? pendingRoomName : "Room-" + newRoomId;
                    RoomInfo ri = new RoomInfo(newRoomId, roomLabel, session.getUserId(), 0, 0);
                    pendingRoomName = null;
                    SwingUtilities.invokeLater(() -> {
                        roomListPanel.getListModel().removeAllElements();
                        roomListPanel.getListModel().addElement(ri);
                    });
                } catch (NumberFormatException ignored) {}
                break;

            case MSG_ROOM_STATE_SYNC:
                roomPanel.setRoomInfo("Room #" + header.getRoomId());
                break;

            case MSG_ERROR:
                final String errMsg = bodyStr;
                SwingUtilities.invokeLater(() -> {
                    roomPanel.appendDanmaku("[Error] " + errMsg);
                    if (tabbedPane.getSelectedIndex() != 2) {
                        JOptionPane.showMessageDialog(this, "Server error: " + errMsg, "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
                break;

            case MSG_JOIN_ROOM:
                session.setCurrentRoomId(header.getRoomId());
                SwingUtilities.invokeLater(() -> {
                    roomPanel.setRoomInfo("Room #" + header.getRoomId() + " - Joined");
                    tabbedPane.setSelectedIndex(2);
                });
                break;

            case MSG_GIFT:
                roomPanel.appendDanmaku("[Gift] " + bodyStr);
                break;

            case MSG_KICK:
                session.setCurrentRoomId(0);
                SwingUtilities.invokeLater(() -> {
                    roomPanel.clear();
                    roomPanel.appendDanmaku("[System] You have been kicked");
                });
                break;

            case MSG_STREAM_START:
                roomPanel.appendDanmaku("[System] STREAM IS LIVE");
                roomPanel.getVideoPanel().setStreamStarted();
                break;

            case MSG_STREAM_STOP:
                roomPanel.appendDanmaku("[System] Stream ended");
                roomPanel.getVideoPanel().setStreamStopped();
                break;

            case MSG_STREAM_FRAME:
                if (body != null && body.length > 0) {
                    roomPanel.getVideoPanel().updateFrame(body);
                }
                break;

            case MSG_HEARTBEAT:
                break;

            default:
                break;
        }
    }

    private void startHeartbeat() {
        heartbeatScheduler.scheduleAtFixedRate(() -> {
            if (connector.isConnected() && session.isLoggedIn()) {
                connector.send(MessageType.MSG_HEARTBEAT, 0,
                        String.valueOf(System.currentTimeMillis()).getBytes(StandardCharsets.UTF_8));
            }
        }, 10, 10, TimeUnit.SECONDS);
    }

    private void loadTestRooms() {
        roomListPanel.getListModel().addElement(new RoomInfo(0, "No rooms yet — create one below", 0, 0, 0));
    }

    @Override
    public void dispose() {
        if (streamer.isStreaming()) {
            streamer.stop();
        }
        connector.disconnect();
        heartbeatScheduler.shutdown();
        super.dispose();
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
