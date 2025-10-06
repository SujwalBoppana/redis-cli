package dev.tbyte.springredisclient.service;

import dev.tbyte.springredisclient.model.Connection;
import java.util.List;
import java.util.Map;

public interface RedisService {
    List<Map<String, Object>> getDatabases(Connection connection);
    long getKeyCount(Connection connection, int dbIndex);
    List<String> scanKeys(Connection connection, int dbIndex, String pattern);
    Map<String, Object> getKeyDetails(Connection connection, int dbIndex, String key);
    Map<String, String> getServerInfo(Connection connection);
}