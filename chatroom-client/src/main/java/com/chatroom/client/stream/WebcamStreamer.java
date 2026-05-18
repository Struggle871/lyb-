package com.chatroom.client.stream;

import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class WebcamStreamer {
    private FrameGrabber grabber;
    private final AtomicBoolean streaming;
    private final AtomicBoolean paused;
    private Thread captureThread;
    private Consumer<byte[]> frameCallback;
    private Consumer<String> diagnosticCallback;
    private float compressionQuality;
    private int targetWidth;
    private int targetHeight;
    private int fps;
    private int nullFrameCount;

    public WebcamStreamer() {
        this.streaming = new AtomicBoolean(false);
        this.paused = new AtomicBoolean(false);
        this.compressionQuality = 0.4f;
        this.targetWidth = 640;
        this.targetHeight = 480;
        this.fps = 15;
        this.nullFrameCount = 0;
    }

    public void setFrameCallback(Consumer<byte[]> callback) {
        this.frameCallback = callback;
    }

    public void setDiagnosticCallback(Consumer<String> callback) {
        this.diagnosticCallback = callback;
    }

    public void setCompressionQuality(float quality) {
        this.compressionQuality = Math.max(0.1f, Math.min(1.0f, quality));
    }

    public void setResolution(int width, int height) {
        this.targetWidth = width;
        this.targetHeight = height;
    }

    public boolean start(int cameraIndex) {
        if (streaming.get()) {
            return false;
        }

        diag("Starting camera detection...");

        grabber = tryOpenCamera(cameraIndex);
        if (grabber == null) {
            grabber = tryOpenCameraDefault();
        }
        if (grabber == null) {
            diag("No physical camera found, using test pattern source");
            grabber = createTestPatternGrabber();
        }

        if (grabber == null) {
            diag("FATAL: Could not create any video source");
            return false;
        }

        diag("Video source started: " + grabber.getClass().getSimpleName());
        streaming.set(true);
        paused.set(false);
        nullFrameCount = 0;

        captureThread = new Thread(this::captureLoop, "webcam-capture");
        captureThread.setDaemon(true);
        captureThread.start();
        return true;
    }

    private FrameGrabber tryOpenCamera(int index) {
        String[] deviceFormats = {"video=" + index, String.valueOf(index)};
        for (String fmt : deviceFormats) {
            try {
                diag("Trying OpenCV camera: " + fmt);
                OpenCVFrameGrabber g = new OpenCVFrameGrabber(index);
                g.setImageWidth(targetWidth);
                g.setImageHeight(targetHeight);
                g.start();
                Frame testFrame = g.grab();
                if (testFrame != null) {
                    diag("OpenCV camera " + index + " works");
                    return g;
                }
                g.stop();
                g.release();
            } catch (Exception e) {
                diag("OpenCV camera " + fmt + " failed: " + e.getMessage());
            }
        }

        try {
            diag("Trying FFmpeg dshow camera...");
            FFmpegFrameGrabber g = new FFmpegFrameGrabber("video=" + "Integrated Camera");
            g.setImageWidth(targetWidth);
            g.setImageHeight(targetHeight);
            g.setFormat("dshow");
            g.start();
            Frame testFrame = g.grab();
            if (testFrame != null) {
                diag("FFmpeg dshow camera works");
                return g;
            }
            g.stop();
            g.release();
        } catch (Exception e) {
            diag("FFmpeg dshow camera failed: " + e.getMessage());
        }

        try {
            diag("Trying FFmpeg vfwcap camera...");
            FFmpegFrameGrabber g = new FFmpegFrameGrabber(String.valueOf(index));
            g.setImageWidth(targetWidth);
            g.setImageHeight(targetHeight);
            g.setFormat("vfwcap");
            g.start();
            Frame testFrame = g.grab();
            if (testFrame != null) {
                diag("FFmpeg vfwcap camera works");
                return g;
            }
            g.stop();
            g.release();
        } catch (Exception e) {
            diag("FFmpeg vfwcap camera failed: " + e.getMessage());
        }

        return null;
    }

    private FrameGrabber tryOpenCameraDefault() {
        try {
            diag("Trying FrameGrabber.createDefault(0)...");
            FrameGrabber g = FrameGrabber.createDefault(0);
            g.setImageWidth(targetWidth);
            g.setImageHeight(targetHeight);
            g.start();
            Frame testFrame = g.grab();
            if (testFrame != null && testFrame.image != null) {
                diag("Default frame grabber works");
                return g;
            }
            g.stop();
            g.release();
        } catch (Exception e) {
            diag("Default grabber failed: " + e.getMessage());
        }
        return null;
    }

    private FrameGrabber createTestPatternGrabber() {
        return new FrameGrabber() {
            private long frameIndex;
            private final long startTime = System.currentTimeMillis();

            @Override
            public void start() throws Exception {}
            @Override
            public void stop() throws Exception {}
            @Override
            public void release() throws Exception {}

            @Override
            public Frame grab() throws Exception {
                try { Thread.sleep(1000 / fps); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                frameIndex++;
                BufferedImage img = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_3BYTE_BGR);
                Graphics2D g2d = img.createGraphics();
                int w = targetWidth;
                int h = targetHeight;

                Color[] bars = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW,
                        Color.CYAN, Color.MAGENTA, Color.WHITE};
                int barW = w / bars.length;
                for (int i = 0; i < bars.length; i++) {
                    g2d.setColor(bars[i]);
                    g2d.fillRect(i * barW, 0, barW, h);
                }

                g2d.setColor(new Color(0, 0, 0, 180));
                g2d.fillRect(0, 0, w, 60);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Consolas", Font.BOLD, 24));
                g2d.drawString("TEST PATTERN - No Camera", 20, 40);

                g2d.setColor(Color.BLACK);
                g2d.fillRect(0, h - 50, w, 50);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Consolas", Font.PLAIN, 18));
                long elapsed = (System.currentTimeMillis() - startTime) / 1000;
                g2d.drawString(String.format("640x480 @ 15fps | Frame: %d | Time: %02d:%02d",
                        frameIndex, elapsed / 60, elapsed % 60), 20, h - 18);

                int crossX = (int)((frameIndex * 3) % w);
                g2d.setColor(Color.WHITE);
                g2d.drawLine(crossX, 0, crossX, h);
                g2d.setColor(Color.BLACK);
                g2d.drawLine(crossX + 1, 0, crossX + 1, h);

                g2d.dispose();
                return new Java2DFrameConverter().convert(img);
            }

            @Override
            public void trigger() throws Exception {}
        };
    }

    public void stop() {
        streaming.set(false);
        if (grabber != null) {
            try {
                grabber.stop();
                grabber.release();
            } catch (FrameGrabber.Exception ignored) {
            }
        }
    }

    public void pause() {
        paused.set(true);
    }

    public void resume() {
        paused.set(false);
    }

    public boolean isStreaming() {
        return streaming.get();
    }

    private void diag(String msg) {
        System.out.println("[WebcamStreamer] " + msg);
        if (diagnosticCallback != null) {
            diagnosticCallback.accept(msg);
        }
    }

    private void captureLoop() {
        Java2DFrameConverter converter = new Java2DFrameConverter();
        long frameIntervalMs = 1000 / fps;

        diag("Capture loop started");

        while (streaming.get()) {
            long frameStart = System.currentTimeMillis();
            try {
                if (!paused.get()) {
                    Frame frame = grabber.grab();
                    if (frame != null && frame.image != null) {
                        nullFrameCount = 0;
                        BufferedImage image = converter.convert(frame);
                        if (image != null) {
                            byte[] jpegBytes = compressToJpeg(image, compressionQuality);
                            if (jpegBytes != null && frameCallback != null) {
                                frameCallback.accept(jpegBytes);
                            }
                        }
                    } else {
                        nullFrameCount++;
                        if (nullFrameCount == 30) {
                            diag("30 consecutive null frames - camera may be disconnected");
                        }
                    }
                }
            } catch (Exception e) {
                diag("Capture error: " + e.getMessage());
                if (streaming.get() && frameCallback != null) {
                    frameCallback.accept(null);
                }
            }

            long elapsed = System.currentTimeMillis() - frameStart;
            long sleepTime = frameIntervalMs - elapsed;
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        diag("Capture loop ended");
    }

    private byte[] compressToJpeg(BufferedImage image, float quality) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.setOutput(ImageIO.createImageOutputStream(baos));
            writer.write(null, new IIOImage(image, null, null), param);
            writer.dispose();
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
}
