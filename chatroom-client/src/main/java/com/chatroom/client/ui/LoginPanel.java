package com.chatroom.client.ui;

import javax.swing.*;
import java.awt.*;

public class LoginPanel extends JPanel {
    private final JTextField userField;
    private final JPasswordField passField;
    private final JButton loginButton;
    private final JLabel statusLabel;

    public LoginPanel() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createTitledBorder("Login"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        add(new JLabel("Username:"), gbc);

        gbc.gridx = 1;
        userField = new JTextField(15);
        userField.setText("host1");
        add(userField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        add(new JLabel("Password:"), gbc);

        gbc.gridx = 1;
        passField = new JPasswordField(15);
        passField.setText("admin");
        add(passField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        loginButton = new JButton("Login");
        add(loginButton, gbc);

        gbc.gridy = 3;
        statusLabel = new JLabel("Not connected");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(statusLabel, gbc);
    }

    public JTextField getUserField() { return userField; }
    public JPasswordField getPassField() { return passField; }
    public JButton getLoginButton() { return loginButton; }
    public JLabel getStatusLabel() { return statusLabel; }
}
