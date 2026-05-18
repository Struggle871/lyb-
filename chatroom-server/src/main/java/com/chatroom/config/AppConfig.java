package com.chatroom.config;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AppConfig {

    @JsonProperty("server")
    private ServerConfig server;

    @JsonProperty("threadPool")
    private ThreadPoolConfig threadPool;

    @JsonProperty("mysql")
    private MysqlConfig mysql;

    @JsonProperty("redis")
    private RedisConfig redis;

    @JsonProperty("heartbeat")
    private HeartbeatConfig heartbeat;

    @JsonProperty("rateLimit")
    private RateLimitConfig rateLimit;

    @JsonProperty("room")
    private RoomConfig room;

    @JsonProperty("filter")
    private FilterConfig filter;

    @JsonProperty("log")
    private LogConfig log;

    public ServerConfig getServer() { return server; }
    public void setServer(ServerConfig server) { this.server = server; }

    public ThreadPoolConfig getThreadPool() { return threadPool; }
    public void setThreadPool(ThreadPoolConfig threadPool) { this.threadPool = threadPool; }

    public MysqlConfig getMysql() { return mysql; }
    public void setMysql(MysqlConfig mysql) { this.mysql = mysql; }

    public RedisConfig getRedis() { return redis; }
    public void setRedis(RedisConfig redis) { this.redis = redis; }

    public HeartbeatConfig getHeartbeat() { return heartbeat; }
    public void setHeartbeat(HeartbeatConfig heartbeat) { this.heartbeat = heartbeat; }

    public RateLimitConfig getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimitConfig rateLimit) { this.rateLimit = rateLimit; }

    public RoomConfig getRoom() { return room; }
    public void setRoom(RoomConfig room) { this.room = room; }

    public FilterConfig getFilter() { return filter; }
    public void setFilter(FilterConfig filter) { this.filter = filter; }

    public LogConfig getLog() { return log; }
    public void setLog(LogConfig log) { this.log = log; }

    public static class ServerConfig {
        private String host;
        private int port;
        private int backlog;
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public int getBacklog() { return backlog; }
        public void setBacklog(int backlog) { this.backlog = backlog; }
    }

    public static class ThreadPoolConfig {
        private int corePoolSize;
        private int maxPoolSize;
        private int keepAliveSeconds;
        private int queueCapacity;
        public int getCorePoolSize() { return corePoolSize; }
        public void setCorePoolSize(int corePoolSize) { this.corePoolSize = corePoolSize; }
        public int getMaxPoolSize() { return maxPoolSize; }
        public void setMaxPoolSize(int maxPoolSize) { this.maxPoolSize = maxPoolSize; }
        public int getKeepAliveSeconds() { return keepAliveSeconds; }
        public void setKeepAliveSeconds(int keepAliveSeconds) { this.keepAliveSeconds = keepAliveSeconds; }
        public int getQueueCapacity() { return queueCapacity; }
        public void setQueueCapacity(int queueCapacity) { this.queueCapacity = queueCapacity; }
    }

    public static class MysqlConfig {
        private String host;
        private int port;
        private String database;
        private String username;
        private String password;
        private int minPoolSize;
        private int maxPoolSize;
        private long idleTimeoutMs;
        private long connectionTimeoutMs;
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getDatabase() { return database; }
        public void setDatabase(String database) { this.database = database; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public int getMinPoolSize() { return minPoolSize; }
        public void setMinPoolSize(int minPoolSize) { this.minPoolSize = minPoolSize; }
        public int getMaxPoolSize() { return maxPoolSize; }
        public void setMaxPoolSize(int maxPoolSize) { this.maxPoolSize = maxPoolSize; }
        public long getIdleTimeoutMs() { return idleTimeoutMs; }
        public void setIdleTimeoutMs(long idleTimeoutMs) { this.idleTimeoutMs = idleTimeoutMs; }
        public long getConnectionTimeoutMs() { return connectionTimeoutMs; }
        public void setConnectionTimeoutMs(long connectionTimeoutMs) { this.connectionTimeoutMs = connectionTimeoutMs; }
    }

    public static class RedisConfig {
        private String host;
        private int port;
        private String password;
        private int database;
        private int minPoolSize;
        private int maxPoolSize;
        private int connectionTimeoutMs;
        private int maxRetries;
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public int getDatabase() { return database; }
        public void setDatabase(int database) { this.database = database; }
        public int getMinPoolSize() { return minPoolSize; }
        public void setMinPoolSize(int minPoolSize) { this.minPoolSize = minPoolSize; }
        public int getMaxPoolSize() { return maxPoolSize; }
        public void setMaxPoolSize(int maxPoolSize) { this.maxPoolSize = maxPoolSize; }
        public int getConnectionTimeoutMs() { return connectionTimeoutMs; }
        public void setConnectionTimeoutMs(int connectionTimeoutMs) { this.connectionTimeoutMs = connectionTimeoutMs; }
        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    }

    public static class HeartbeatConfig {
        private int clientIntervalSeconds;
        private int serverTimeoutSeconds;
        private int loginTimeoutSeconds;
        public int getClientIntervalSeconds() { return clientIntervalSeconds; }
        public void setClientIntervalSeconds(int clientIntervalSeconds) { this.clientIntervalSeconds = clientIntervalSeconds; }
        public int getServerTimeoutSeconds() { return serverTimeoutSeconds; }
        public void setServerTimeoutSeconds(int serverTimeoutSeconds) { this.serverTimeoutSeconds = serverTimeoutSeconds; }
        public int getLoginTimeoutSeconds() { return loginTimeoutSeconds; }
        public void setLoginTimeoutSeconds(int loginTimeoutSeconds) { this.loginTimeoutSeconds = loginTimeoutSeconds; }
    }

    public static class RateLimitConfig {
        private int danmakuPerUserPerSecond;
        private int danmakuPerRoomPerSecond;
        private int burstAllowance;
        public int getDanmakuPerUserPerSecond() { return danmakuPerUserPerSecond; }
        public void setDanmakuPerUserPerSecond(int danmakuPerUserPerSecond) { this.danmakuPerUserPerSecond = danmakuPerUserPerSecond; }
        public int getDanmakuPerRoomPerSecond() { return danmakuPerRoomPerSecond; }
        public void setDanmakuPerRoomPerSecond(int danmakuPerRoomPerSecond) { this.danmakuPerRoomPerSecond = danmakuPerRoomPerSecond; }
        public int getBurstAllowance() { return burstAllowance; }
        public void setBurstAllowance(int burstAllowance) { this.burstAllowance = burstAllowance; }
    }

    public static class RoomConfig {
        private int maxRoomCount;
        private int recentDanmakuCacheSize;
        private int onlineCountSyncIntervalSeconds;
        public int getMaxRoomCount() { return maxRoomCount; }
        public void setMaxRoomCount(int maxRoomCount) { this.maxRoomCount = maxRoomCount; }
        public int getRecentDanmakuCacheSize() { return recentDanmakuCacheSize; }
        public void setRecentDanmakuCacheSize(int recentDanmakuCacheSize) { this.recentDanmakuCacheSize = recentDanmakuCacheSize; }
        public int getOnlineCountSyncIntervalSeconds() { return onlineCountSyncIntervalSeconds; }
        public void setOnlineCountSyncIntervalSeconds(int onlineCountSyncIntervalSeconds) { this.onlineCountSyncIntervalSeconds = onlineCountSyncIntervalSeconds; }
    }

    public static class FilterConfig {
        private String sensitiveWordsFile;
        private int reloadIntervalMinutes;
        private int maxContentLength;
        public String getSensitiveWordsFile() { return sensitiveWordsFile; }
        public void setSensitiveWordsFile(String sensitiveWordsFile) { this.sensitiveWordsFile = sensitiveWordsFile; }
        public int getReloadIntervalMinutes() { return reloadIntervalMinutes; }
        public void setReloadIntervalMinutes(int reloadIntervalMinutes) { this.reloadIntervalMinutes = reloadIntervalMinutes; }
        public int getMaxContentLength() { return maxContentLength; }
        public void setMaxContentLength(int maxContentLength) { this.maxContentLength = maxContentLength; }
    }

    public static class LogConfig {
        private String level;
        private String filePath;
        private int maxHistoryDays;
        private int maxFileSizeMB;
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public String getFilePath() { return filePath; }
        public void setFilePath(String filePath) { this.filePath = filePath; }
        public int getMaxHistoryDays() { return maxHistoryDays; }
        public void setMaxHistoryDays(int maxHistoryDays) { this.maxHistoryDays = maxHistoryDays; }
        public int getMaxFileSizeMB() { return maxFileSizeMB; }
        public void setMaxFileSizeMB(int maxFileSizeMB) { this.maxFileSizeMB = maxFileSizeMB; }
    }
}
