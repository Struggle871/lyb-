package com.chatroom;

import com.chatroom.config.AppConfig;
import com.chatroom.config.ConfigLoader;
import com.chatroom.data.mysql.DataSourceManager;
import com.chatroom.data.redis.RedisClient;
import com.chatroom.data.repository.*;
import com.chatroom.filter.SensitiveFilter;
import com.chatroom.model.SensitiveWord;
import com.chatroom.net.ConnectionManager;
import com.chatroom.net.NioServer;
import com.chatroom.net.TimerWheel;
import com.chatroom.service.*;
import com.chatroom.service.broadcast.BroadcastService;
import com.chatroom.thread.WorkerPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ChatRoomServer {
    private static final Logger logger = LoggerFactory.getLogger(ChatRoomServer.class);

    private AppConfig config;
    private WorkerPool workerPool;
    private DataSourceManager dataSourceManager;
    private RedisClient redisClient;
    private ConnectionManager connectionManager;
    private TimerWheel timerWheel;
    private SensitiveFilter sensitiveFilter;
    private BroadcastService broadcastService;
    private AuthService authService;
    private RoomService roomService;
    private DanmakuService danmakuService;
    private MessageDispatcher messageDispatcher;
    private NioServer nioServer;

    public void start(String configPath) throws Exception {
        logger.info("=== ChatRoom Server Starting ===");

        logger.info("Step 1: Loading configuration...");
        config = ConfigLoader.loadFromFile(configPath);

        logger.info("Step 2: Initializing worker pool...");
        workerPool = new WorkerPool();
        workerPool.init(config.getThreadPool());

        logger.info("Step 3: Initializing MySQL datasource...");
        dataSourceManager = DataSourceManager.getInstance();
        dataSourceManager.init(config.getMysql());

        logger.info("Step 4: Initializing Redis client...");
        redisClient = RedisClient.getInstance();
        redisClient.init(config.getRedis());

        logger.info("Step 5: Initializing connection manager...");
        connectionManager = new ConnectionManager();

        logger.info("Step 6: Initializing timer wheel...");
        timerWheel = new TimerWheel(60, 1000);

        logger.info("Step 7: Loading sensitive words...");
        sensitiveFilter = new SensitiveFilter();
        loadSensitiveWords();

        logger.info("Step 8: Initializing broadcast service...");
        broadcastService = new BroadcastService(connectionManager);

        logger.info("Step 9: Initializing repositories...");
        UserRepository userRepository = new UserRepository();
        RoomRepository roomRepository = new RoomRepository();
        RoomMemberRepository roomMemberRepository = new RoomMemberRepository();
        DanmakuRepository danmakuRepository = new DanmakuRepository();

        logger.info("Step 10: Initializing business services...");
        authService = new AuthService(userRepository, connectionManager, redisClient);
        roomService = new RoomService(roomRepository, roomMemberRepository,
                connectionManager, broadcastService, redisClient);
        danmakuService = new DanmakuService(connectionManager, broadcastService,
                sensitiveFilter, redisClient);

        logger.info("Step 11: Initializing message dispatcher...");
        messageDispatcher = new MessageDispatcher(authService, roomService, danmakuService, connectionManager);

        logger.info("Step 12: Starting NIO server...");
        nioServer = new NioServer(config.getServer(), config.getHeartbeat(),
                connectionManager, workerPool, timerWheel, messageDispatcher);

        logger.info("Step 13: Starting sensitive words reload scheduler...");
        workerPool.scheduleAtFixedRate(() -> {
            try {
                SensitiveWordRepository swRepo = new SensitiveWordRepository();
                List<SensitiveWord> words = swRepo.loadAll();
                sensitiveFilter.reload(words);
            } catch (Exception e) {
                logger.error("Failed to reload sensitive words", e);
            }
        }, config.getFilter().getReloadIntervalMinutes(),
                config.getFilter().getReloadIntervalMinutes(), TimeUnit.MINUTES);

        logger.info("=== ChatRoom Server Started ===");

        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));

        nioServer.start();
    }

    private void loadSensitiveWords() {
        SensitiveWordRepository swRepo = new SensitiveWordRepository();
        List<SensitiveWord> words = swRepo.loadAll();
        if (words.isEmpty()) {
            logger.warn("No sensitive words loaded from database, using empty filter");
        } else {
            sensitiveFilter.loadSensitiveWords(words);
            logger.info("Loaded {} sensitive words", words.size());
        }
    }

    public void shutdown() {
        logger.info("=== ChatRoom Server Shutting Down ===");

        if (nioServer != null) {
            nioServer.stop();
        }
        if (workerPool != null) {
            workerPool.shutdown();
        }
        if (connectionManager != null) {
            connectionManager.shutdown();
        }
        if (redisClient != null) {
            redisClient.shutdown();
        }
        if (dataSourceManager != null) {
            dataSourceManager.shutdown();
        }

        logger.info("=== ChatRoom Server Shutdown Complete ===");
    }

    private static String resolveConfigPath(String path) {
        File f = new File(path);
        if (f.exists()) {
            return f.getAbsolutePath();
        }

        String userDir = System.getProperty("user.dir");
        f = new File(userDir, path);
        if (f.exists()) {
            return f.getAbsolutePath();
        }

        f = new File(userDir, "chatroom-server" + File.separator + path);
        if (f.exists()) {
            return f.getAbsolutePath();
        }

        return new File(userDir, path).getAbsolutePath();
    }

    public static void main(String[] args) {
        String configPath = "config/app.json";
        if (args.length > 0) {
            configPath = args[0];
        }

        String resolvedPath = resolveConfigPath(configPath);
        logger.info("Config path resolved to: {}", resolvedPath);

        ChatRoomServer server = new ChatRoomServer();
        try {
            server.start(resolvedPath);
        } catch (Exception e) {
            logger.error("Failed to start server", e);
            System.exit(1);
        }
    }
}
