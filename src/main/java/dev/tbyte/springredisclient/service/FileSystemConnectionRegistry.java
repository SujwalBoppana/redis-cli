package dev.tbyte.springredisclient.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.tbyte.springredisclient.model.Connection;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;

@Service
public class FileSystemConnectionRegistry implements ConnectionRegistry {

    private final Path configPath;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<Connection> connections = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();

    public FileSystemConnectionRegistry() throws IOException {
        String userHome = System.getProperty("user.home");
        Path appDir;
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            appDir = Paths.get(userHome, "AppData", "Roaming", "tbyte-spring-redis-client");
        } else {
            appDir = Paths.get(userHome, ".config", "tbyte-spring-redis-client");
        }

        Files.createDirectories(appDir);
        this.configPath = appDir.resolve("connections.json");
        loadConnections();
    }

    private void loadConnections() throws IOException {
        synchronized (lock) {
            if (Files.exists(configPath)) {
                byte[] jsonData = Files.readAllBytes(configPath);
                if (jsonData.length > 0) {
                    List<Connection> loadedConnections = objectMapper.readValue(jsonData, new TypeReference<>() {});
                    connections.addAll(loadedConnections);
                }
            } else {
                Files.createFile(configPath);
            }
        }
    }

    private void persistConnections() throws IOException {
        byte[] jsonData = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(connections);
        Files.write(configPath, jsonData);
    }

    @Override
    public void save(Connection connection) throws IOException {
        synchronized (lock) {
            if (connection.getId() == null || connection.getId().isEmpty()) {
                connection.setId(UUID.randomUUID().toString());
                connections.add(connection);
            } else {
                OptionalInt indexOpt = IntStream.range(0, connections.size())
                        .filter(i -> connections.get(i).getId().equals(connection.getId()))
                        .findFirst();

                if (indexOpt.isPresent()) {
                    connections.set(indexOpt.getAsInt(), connection);
                } else {
                    connections.add(connection);
                }
            }
            persistConnections();
        }
    }

    @Override
    public Optional<Connection> findById(String id) {
        return connections.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst();
    }

    @Override
    public List<Connection> findAll() {
        return new ArrayList<>(connections);
    }

    @Override
    public void deleteById(String id) throws IOException {
        synchronized (lock) {
            connections.removeIf(c -> c.getId().equals(id));
            persistConnections();
        }
    }
}