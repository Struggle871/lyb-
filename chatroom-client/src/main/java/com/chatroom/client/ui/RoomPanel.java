package com.chatroom.client.ui;

import javax.swing.*;
import java.awt.*;

public class RoomPanel extends JPanel {
    private final JTextArea danmakuArea;
    private final JTextField inputField;
    private final JButton sendButton;
    private final JButton leaveButton;
    private final JButton closeButton;
    private final JButton streamButton;
    private final JLabel roomInfoLabel;
    private final JScrollPane danmakuScrollPane;
    private final VideoDisplayPanel videoPanel;
    private final JSplitPane splitPane;

    public RoomPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Chat Room"));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        roomInfoLabel = new JLabel("Not in a room");
        leaveButton = new JButton("Leave");
        closeButton = new JButton("Close Room");
        streamButton = new JButton("Start Stream");
        topPanel.add(roomInfoLabel);
        topPanel.add(leaveButton);
        topPanel.add(closeButton);
        topPanel.add(Box.createHorizontalStrut(20));
        topPanel.add(streamButton);
        add(topPanel, BorderLayout.NORTH);

        videoPanel = new VideoDisplayPanel();

        danmakuArea = new JTextArea();
        danmakuArea.setEditable(false);
        danmakuArea.setLineWrap(true);
        danmakuArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        danmakuScrollPane = new JScrollPane(danmakuArea);
        danmakuScrollPane.setPreferredSize(new Dimension(280, 400));
        danmakuScrollPane.setMinimumSize(new Dimension(200, 200));

        JPanel danmakuContainer = new JPanel(new BorderLayout());
        danmakuContainer.setBorder(BorderFactory.createTitledBorder("Danmaku"));
        danmakuContainer.add(danmakuScrollPane, BorderLayout.CENTER);

        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, videoPanel, danmakuContainer);
        splitPane.setResizeWeight(0.65);
        splitPane.setDividerLocation(450);
        add(splitPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(5, 0));
        inputField = new JTextField();
        inputField.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        sendButton = new JButton("Send");
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public JTextArea getDanmakuArea() { return danmakuArea; }
    public JTextField getInputField() { return inputField; }
    public JButton getSendButton() { return sendButton; }
    public JButton getLeaveButton() { return leaveButton; }
    public JLabel getRoomInfoLabel() { return roomInfoLabel; }
    public JButton getCloseButton() { return closeButton; }
    public JButton getStreamButton() { return streamButton; }
    public VideoDisplayPanel getVideoPanel() { return videoPanel; }
    public JSplitPane getSplitPane() { return splitPane; }

    public void appendDanmaku(String text) {
        SwingUtilities.invokeLater(() -> {
            danmakuArea.append(text + "\n");
            danmakuArea.setCaretPosition(danmakuArea.getDocument().getLength());
        });
    }

    public void setRoomInfo(String info) {
        SwingUtilities.invokeLater(() -> roomInfoLabel.setText(info));
    }

    public void clear() {
        SwingUtilities.invokeLater(() -> {
            danmakuArea.setText("");
            roomInfoLabel.setText("Not in a room");
            videoPanel.setStreamStopped();
            streamButton.setText("Start Stream");
        });
    }
}
