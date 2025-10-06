package dev.tbyte.springredisclient.service;

import dev.tbyte.springredisclient.model.Connection;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LettuceRedisService implements RedisService {

    @Override
    public List<Map<String, Object>> getDatabases(Connection connectionDetails) {
        List<Map<String, Object>> databases = new ArrayList<>();
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();

            String info = commands.info("keyspace");
            Pattern pattern = Pattern.compile("^db(\\d+):keys=(\\d+),expires=(\\d+),avg_ttl=(\\d+)");
            String[] lines = info.split("\\r?\\n");

            for (String line : lines) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.matches()) {
                    Map<String, Object> dbInfo = new HashMap<>();
                    int dbIndex = Integer.parseInt(matcher.group(1));
                    long keys = Long.parseLong(matcher.group(2));
                    dbInfo.put("index", dbIndex);
                    dbInfo.put("keys", keys);
                    databases.add(dbInfo);
                }
            }

            connection.close();
        }
        return databases;
    }

    @Override
    public long getKeyCount(Connection connectionDetails, int dbIndex) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);
            long keyCount = commands.dbsize();
            connection.close();
            return keyCount;
        }
    }

    private String buildRedisUri(Connection connection) {
        if (connection.getUsername() != null && !connection.getUsername().isEmpty() && connection.getPassword() != null && !connection.getPassword().isEmpty()) {
            return String.format("redis://%s:%s@%s:%d", connection.getUsername(), connection.getPassword(), connection.getHost(), connection.getPort());
        } else if (connection.getPassword() != null && !connection.getPassword().isEmpty()) {
            return String.format("redis://:%s@%s:%d", connection.getPassword(), connection.getHost(), connection.getPort());
        }
        return String.format("redis://%s:%d", connection.getHost(), connection.getPort());
    }

    @Override
    public List<String> scanKeys(Connection connectionDetails, int dbIndex, String pattern) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);
            List<String> keys = commands.keys(pattern);
            connection.close();
            return keys;
        }
    }

    @Override
    public Map<String, Object> getKeyDetails(Connection connectionDetails, int dbIndex, String key) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);

            Map<String, Object> details = new HashMap<>();
            String type = commands.type(key);
            details.put("type", type);
            details.put("ttl", commands.ttl(key));

            switch (type) {
                case "string":
                    details.put("value", commands.get(key));
                    break;
                case "list":
                    details.put("value", commands.lrange(key, 0, -1));
                    break;
                case "hash":
                    details.put("value", commands.hgetall(key));
                    break;
                case "set":
                    details.put("value", commands.smembers(key));
                    break;
                case "zset":
                    details.put("value", commands.zrangeWithScores(key, 0, -1));
                    break;
            }

            connection.close();
            return details;
        }
    }

    @Override
    public Map<String, String> getServerInfo(Connection connectionDetails) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            String info = commands.info();
            connection.close();

            Map<String, String> infoMap = new HashMap<>();
            String[] lines = info.split("\\r?\\n");
            for (String line : lines) {
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(":", 2);
                if (parts.length == 2) {
                    infoMap.put(parts[0], parts[1]);
                }
            }
            return infoMap;
        }
    }

    @Override
    public void deleteKey(Connection connectionDetails, int dbIndex, String key) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);
            commands.del(key);
            connection.close();
        }
    }

    @Override
    public void addKey(Connection connectionDetails, int dbIndex, String key, String value, String type) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);

            switch (type) {
                case "string":
                    commands.set(key, value);
                    break;
                case "list":
                    commands.lpush(key, value);
                    break;
                case "hash":
                    // Assuming value is in "field:value" format
                    String[] parts = value.split(":", 2);
                    if (parts.length == 2) {
                        commands.hset(key, parts[0], parts[1]);
                    }
                    break;
                case "set":
                    commands.sadd(key, value);
                    break;
                case "zset":
                    // Assuming value is in "score:member" format
                    String[] zsetParts = value.split(":", 2);
                    if (zsetParts.length == 2) {
                        commands.zadd(key, Double.parseDouble(zsetParts[0]), zsetParts[1]);
                    }
                    break;
            }
            connection.close();
        }
    }

    @Override
    public void updateValue(Connection connectionDetails, int dbIndex, String key, Map<String, String> allRequestParams) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            commands.select(dbIndex);

            String type = allRequestParams.get("type");
            String value = allRequestParams.get("value");

            switch (type) {
                case "string":
                    commands.set(key, value);
                    break;
                case "list":
                    long index = Long.parseLong(allRequestParams.get("index"));
                    commands.lset(key, index, value);
                    break;
                case "hash":
                    String field = allRequestParams.get("field");
                    commands.hset(key, field, value);
                    break;
            }
            connection.close();
        }
    }

    @Override
    public String testConnection(Connection connectionDetails) {
        try (RedisClient redisClient = RedisClient.create(buildRedisUri(connectionDetails))) {
            StatefulRedisConnection<String, String> connection = redisClient.connect();
            RedisCommands<String, String> commands = connection.sync();
            String response = commands.ping();
            connection.close();
            return response;
        }
    }
}