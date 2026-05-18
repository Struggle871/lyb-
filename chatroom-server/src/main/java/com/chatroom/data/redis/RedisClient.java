package com.chatroom.data.redis;

import com.chatroom.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.params.SetParams;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class RedisClient {
    private static final Logger logger = LoggerFactory.getLogger(RedisClient.class);

    private static RedisClient instance;
    private JedisPool jedisPool;

    private RedisClient() {}

    public static synchronized RedisClient getInstance() {
        if (instance == null) {
            instance = new RedisClient();
        }
        return instance;
    }

    public void init(AppConfig.RedisConfig config) {
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMinIdle(config.getMinPoolSize());
        poolConfig.setMaxTotal(config.getMaxPoolSize());
        poolConfig.setMaxWaitMillis(config.getConnectionTimeoutMs());

        if (config.getPassword() != null && !config.getPassword().isEmpty()) {
            jedisPool = new JedisPool(poolConfig, config.getHost(), config.getPort(),
                    config.getConnectionTimeoutMs(), config.getPassword(), config.getDatabase());
        } else {
            jedisPool = new JedisPool(poolConfig, config.getHost(), config.getPort(),
                    config.getConnectionTimeoutMs(), null, config.getDatabase());
        }
        logger.info("Redis client initialized: {}:{}/{}", config.getHost(), config.getPort(), config.getDatabase());
    }

    public void shutdown() {
        if (jedisPool != null) {
            jedisPool.close();
            logger.info("Redis client closed");
        }
    }

    private <T> T execute(RedisFunction<T> function) {
        try (Jedis jedis = jedisPool.getResource()) {
            return function.apply(jedis);
        } catch (Exception e) {
            logger.error("Redis operation failed", e);
            return null;
        }
    }

    public String set(String key, String value) {
        return execute(j -> j.set(key, value));
    }

    public String setex(String key, long seconds, String value) {
        return execute(j -> j.setex(key, seconds, value));
    }

    public String setnx(String key, String value) {
        SetParams params = SetParams.setParams().nx();
        return execute(j -> j.set(key, value, params));
    }

    public String get(String key) {
        return execute(j -> j.get(key));
    }

    public Long del(String key) {
        return execute(j -> j.del(key));
    }

    public Boolean exists(String key) {
        return execute(j -> j.exists(key));
    }

    public Long expire(String key, long seconds) {
        return execute(j -> j.expire(key, seconds));
    }

    public Long sadd(String key, String... members) {
        return execute(j -> j.sadd(key, members));
    }

    public Long srem(String key, String... members) {
        return execute(j -> j.srem(key, members));
    }

    public Set<String> smembers(String key) {
        return execute(j -> j.smembers(key));
    }

    public Boolean sismember(String key, String member) {
        return execute(j -> j.sismember(key, member));
    }

    public Long scard(String key) {
        return execute(j -> j.scard(key));
    }

    public Long hset(String key, String field, String value) {
        return execute(j -> j.hset(key, field, value));
    }

    public String hget(String key, String field) {
        return execute(j -> j.hget(key, field));
    }

    public Map<String, String> hgetAll(String key) {
        return execute(j -> j.hgetAll(key));
    }

    public Long hincrBy(String key, String field, long value) {
        return execute(j -> j.hincrBy(key, field, value));
    }

    public Long lpush(String key, String... values) {
        return execute(j -> j.lpush(key, values));
    }

    public String ltrim(String key, long start, long stop) {
        return execute(j -> j.ltrim(key, start, stop));
    }

    public List<String> lrange(String key, long start, long stop) {
        return execute(j -> j.lrange(key, start, stop));
    }

    public Long zadd(String key, double score, String member) {
        return execute(j -> j.zadd(key, score, member));
    }

    public Long zrem(String key, String... members) {
        return execute(j -> j.zrem(key, members));
    }

    public List<String> zrevrange(String key, long start, long stop) {
        return execute(j -> j.zrevrange(key, start, stop));
    }

    public String incr(String key) {
        Long result = execute(j -> j.incr(key));
        return result != null ? result.toString() : null;
    }

    public Long ttl(String key) {
        return execute(j -> j.ttl(key));
    }

    public JedisPool getJedisPool() {
        return jedisPool;
    }

    @FunctionalInterface
    private interface RedisFunction<T> {
        T apply(Jedis jedis);
    }
}
