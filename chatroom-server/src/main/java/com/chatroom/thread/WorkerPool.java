package com.chatroom.thread;

import com.chatroom.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class WorkerPool {
    private static final Logger logger = LoggerFactory.getLogger(WorkerPool.class);

    private ThreadPoolExecutor executor;
    private ScheduledExecutorService scheduledExecutor;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public void init(AppConfig.ThreadPoolConfig config) {
        int corePoolSize = config.getCorePoolSize() > 0 ? config.getCorePoolSize()
                : Runtime.getRuntime().availableProcessors() * 2;
        int maxPoolSize = config.getMaxPoolSize() > 0 ? config.getMaxPoolSize() : corePoolSize * 2;

        executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                config.getKeepAliveSeconds(),
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(config.getQueueCapacity()),
                new ThreadFactory() {
                    private final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                    private int count = 0;
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread t = new Thread(r, "worker-" + (++count));
                        t.setDaemon(true);
                        return t;
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        scheduledExecutor = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "scheduler-" + System.currentTimeMillis());
            t.setDaemon(true);
            return t;
        });

        running.set(true);
        logger.info("WorkerPool initialized: corePool={}, maxPool={}, queueCapacity={}",
                corePoolSize, maxPoolSize, config.getQueueCapacity());
    }

    public void submit(Task task) {
        if (!running.get()) {
            logger.warn("WorkerPool is not running, rejecting task: {}", task.getTaskId());
            return;
        }
        executor.execute(task.getCallback());
    }

    public void submit(Runnable runnable) {
        if (!running.get()) {
            logger.warn("WorkerPool is not running, rejecting task");
            return;
        }
        executor.execute(runnable);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
        return scheduledExecutor.scheduleAtFixedRate(command, initialDelay, period, unit);
    }

    public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit) {
        return scheduledExecutor.schedule(command, delay, unit);
    }

    public void shutdown() {
        running.set(false);
        if (executor != null) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (scheduledExecutor != null) {
            scheduledExecutor.shutdown();
            try {
                if (!scheduledExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduledExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduledExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        logger.info("WorkerPool shut down");
    }

    public boolean isRunning() {
        return running.get();
    }
}
