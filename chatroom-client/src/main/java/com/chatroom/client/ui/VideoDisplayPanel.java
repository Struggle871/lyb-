package com.chatroom.client.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

public class VideoDisplayPanel extends JPanel {
    private BufferedImage currentFrame;
    private boolean isStreaming;
    private final JLabel statusLabel;
    private final JLabel fpsLabel;
    private long frameCount;
    private long fpsStartTime;
    private double currentFps;

    public VideoDisplayPanel() {
        setBackground(Color.BLACK);
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(640, 480));
        setMinimumSize(new Dimension(320, 240));
        setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));

        JPanel overlayPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        overlayPanel.setOpaque(false);
        statusLabel = new JLabel("Waiting for stream...");
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        fpsLabel = new JLabel("");
        fpsLabel.setForeground(Color.GREEN);
        fpsLabel.setFont(new Font("Consolas", Font.PLAIN, 14));
        overlayPanel.add(statusLabel);
        overlayPanel.add(fpsLabel);
        add(overlayPanel, BorderLayout.SOUTH);
    }

    public void updateFrame(byte[] jpegData) {
        if (jpegData == null || jpegData.length == 0) {
            return;
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpegData));
            if (img != null) {
                synchronized (this) {
                    currentFrame = img;
                    isStreaming = true;
                }
                updateFps();
                repaint();
            }
        } catch (Exception ignored) {
        }
    }

    public void setStreamStarted() {
        SwingUtilities.invokeLater(() -> {
            isStreaming = true;
            frameCount = 0;
            fpsStartTime = System.currentTimeMillis();
            statusLabel.setText("LIVE");
            statusLabel.setForeground(Color.RED);
            repaint();
        });
    }

    public void setStreamStopped() {
        SwingUtilities.invokeLater(() -> {
            isStreaming = false;
            currentFrame = null;
            frameCount = 0;
            currentFps = 0;
            statusLabel.setText("Stream ended");
            statusLabel.setForeground(Color.WHITE);
            fpsLabel.setText("");
            repaint();
        });
    }

    public boolean isStreaming() {
        return isStreaming;
    }

    private void updateFps() {
        frameCount++;
        long now = System.currentTimeMillis();
        long elapsed = now - fpsStartTime;
        if (elapsed >= 1000) {
            currentFps = frameCount * 1000.0 / elapsed;
            frameCount = 0;
            fpsStartTime = now;
            SwingUtilities.invokeLater(() ->
                    fpsLabel.setText(String.format("FPS: %.1f", currentFps)));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BufferedImage frame;
        synchronized (this) {
            frame = currentFrame;
        }
        if (frame != null) {
            int panelW = getWidth();
            int panelH = getHeight();
            int imgW = frame.getWidth();
            int imgH = frame.getHeight();
            double scale = Math.min((double) panelW / imgW, (double) panelH / imgH);
            int drawW = (int) (imgW * scale);
            int drawH = (int) (imgH * scale);
            int drawX = (panelW - drawW) / 2;
            int drawY = (panelH - drawH) / 2;
            g.drawImage(frame, drawX, drawY, drawW, drawH, null);
        } else {
            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
            String msg = isStreaming ? "Loading..." : "No video signal";
            FontMetrics fm = g.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(msg)) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(Color.GRAY);
            g.drawString(msg, x, y);
        }
    }
}
