package com.chatroom.net;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class TimerWheel {
    private static final Logger logger = LoggerFactory.getLogger(TimerWheel.class);

    private final int slotCount;
    private final long tickMs;
    private final List<ConcurrentLinkedQueue<TimerTask>> slots;
    private int currentSlot;
    private volatile boolean running;

    public TimerWheel(int slotCount, long tickMs) {
        this.slotCount = slotCount;
        this.tickMs = tickMs;
        this.slots = new ArrayList<>(slotCount);
        for (int i = 0; i < slotCount; i++) {
            slots.add(new ConcurrentLinkedQueue<>());
        }
        this.currentSlot = 0;
        this.running = false;
    }

    public void start() {
        running = true;
        logger.info("TimerWheel started: slots={}, tickMs={}ms", slotCount, tickMs);
    }

    public void stop() {
        running = false;
        logger.info("TimerWheel stopped");
    }

    public boolean isRunning() {
        return running;
    }

    public void addTask(long connectionId, TimerTaskType type) {
        int slot = (currentSlot + calculateSlotDistance(type)) % slotCount;
        slots.get(slot).offer(new TimerTask(connectionId, type));
    }

    private int calculateSlotDistance(TimerTaskType type) {
        switch (type) {
            case HEARTBEAT_CHECK:
                return 3;
            case LOGIN_TIMEOUT:
                return 3;
            default:
                return 3;
        }
    }

    public List<TimerTask> tick() {
        List<TimerTask> tasks = new ArrayList<>();
        ConcurrentLinkedQueue<TimerTask> slot = slots.get(currentSlot);
        TimerTask task;
        while ((task = slot.poll()) != null) {
            tasks.add(task);
        }
        currentSlot = (currentSlot + 1) % slotCount;
        return tasks;
    }

    public static class TimerTask {
        private final long connectionId;
        private final TimerTaskType type;

        public TimerTask(long connectionId, TimerTaskType type) {
            this.connectionId = connectionId;
            this.type = type;
        }

        public long getConnectionId() { return connectionId; }
        public TimerTaskType getType() { return type; }
    }

    public enum TimerTaskType {
        HEARTBEAT_CHECK,
        LOGIN_TIMEOUT,
        IDLE_CHECK
    }
}
