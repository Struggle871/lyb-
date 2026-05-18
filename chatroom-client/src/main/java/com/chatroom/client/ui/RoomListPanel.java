package com.chatroom.client.ui;

import com.chatroom.client.model.RoomInfo;

import javax.swing.*;
import java.awt.*;

public class RoomListPanel extends JPanel {
    private final DefaultListModel<RoomInfo> listModel;
    private final JList<RoomInfo> roomList;
    private final JButton joinButton;
    private final JButton createButton;
    private final JTextField roomNameField;
    private final JLabel onlineLabel;

    public RoomListPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Rooms"));

        listModel = new DefaultListModel<>();
        roomList = new JList<>(listModel);
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.setCellRenderer(new RoomListCellRenderer());
        JScrollPane scrollPane = new JScrollPane(roomList);
        scrollPane.setPreferredSize(new Dimension(300, 200));
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        joinButton = new JButton("Join");
        createButton = new JButton("Create");
        roomNameField = new JTextField(12);
        onlineLabel = new JLabel("Total: 0");

        bottomPanel.add(joinButton);
        bottomPanel.add(new JLabel("Name:"));
        bottomPanel.add(roomNameField);
        bottomPanel.add(createButton);
        bottomPanel.add(onlineLabel);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public DefaultListModel<RoomInfo> getListModel() { return listModel; }
    public JList<RoomInfo> getRoomList() { return roomList; }
    public JButton getJoinButton() { return joinButton; }
    public JButton getCreateButton() { return createButton; }
    public JTextField getRoomNameField() { return roomNameField; }
    public JLabel getOnlineLabel() { return onlineLabel; }

    private static class RoomListCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                                                        int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof RoomInfo) {
                setText(value.toString());
            }
            return this;
        }
    }
}
