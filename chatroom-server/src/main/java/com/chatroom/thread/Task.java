package com.chatroom.thread;

import java.util.concurrent.atomic.AtomicLong;

public class Task {
    private static final AtomicLong TASK_ID_GEN = new AtomicLong(0);

    private final long taskId;
    private final Runnable callback;
    private final long roomId;
    private final long userId;
    private final int fd;

    public Task(Runnable callback, long roomId, long userId, int fd) {
        this.taskId = TASK_ID_GEN.incrementAndGet();
        this.callback = callback;
        this.roomId = roomId;
        this.userId = userId;
        this.fd = fd;
    }

    public long getTaskId() { return taskId; }
    public Runnable getCallback() { return callback; }
    public long getRoomId() { return roomId; }
    public long getUserId() { return userId; }
    public int getFd() { return fd; }
}
