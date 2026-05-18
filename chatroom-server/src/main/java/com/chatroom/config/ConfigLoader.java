package com.chatroom.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

public class ConfigLoader {
    private static final Logger logger = LoggerFactory.getLogger(ConfigLoader.class);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static AppConfig loadFromFile(String path) {
        try {
            AppConfig config = objectMapper.readValue(new File(path), AppConfig.class);
            logger.info("Config loaded from file: {}", path);
            return config;
        } catch (IOException e) {
            logger.error("Failed to load config from file: {}", path, e);
            throw new RuntimeException("Failed to load config: " + path, e);
        }
    }

    public static AppConfig loadFromResource(String resourcePath) {
        try (InputStream is = ConfigLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("Config resource not found: " + resourcePath);
            }
            AppConfig config = objectMapper.readValue(is, AppConfig.class);
            logger.info("Config loaded from resource: {}", resourcePath);
            return config;
        } catch (IOException e) {
            logger.error("Failed to load config from resource: {}", resourcePath, e);
            throw new RuntimeException("Failed to load config: " + resourcePath, e);
        }
    }
}
