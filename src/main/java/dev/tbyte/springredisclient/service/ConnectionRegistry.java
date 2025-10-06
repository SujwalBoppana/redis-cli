package dev.tbyte.springredisclient.service;

import dev.tbyte.springredisclient.model.Connection;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface ConnectionRegistry {
    void save(Connection connection) throws IOException;
    Optional<Connection> findById(String id);
    List<Connection> findAll();
    void deleteById(String id) throws IOException;
}