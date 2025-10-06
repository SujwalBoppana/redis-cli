package dev.tbyte.springredisclient.controller;

import dev.tbyte.springredisclient.model.Connection;
import dev.tbyte.springredisclient.service.ConnectionRegistry;
import dev.tbyte.springredisclient.service.RedisService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/connections")
public class ConnectionController {

    private final ConnectionRegistry connectionRegistry;
    private final RedisService redisService;

    public ConnectionController(ConnectionRegistry connectionRegistry, RedisService redisService) {
        this.connectionRegistry = connectionRegistry;
        this.redisService = redisService;
    }

    @GetMapping("/{id}")
    public String viewConnection(@PathVariable String id, Model model) {
        connectionRegistry.findById(id).ifPresent(connection -> {
            model.addAttribute("connection", connection);
            List<Map<String, Object>> databasesFromRedis = redisService.getDatabases(connection);
            List<dev.tbyte.springredisclient.model.Database> aliases = connection.getDatabases() != null ? connection.getDatabases() : new java.util.ArrayList<>();

            List<Map<String, Object>> mergedDatabases = databasesFromRedis.stream().map(dbMap -> {
                int dbIndex = (int) dbMap.get("index");
                String alias = aliases.stream()
                        .filter(db -> db.getIndex() == dbIndex)
                        .map(dev.tbyte.springredisclient.model.Database::getAlias)
                        .findFirst()
                        .orElse("");
                dbMap.put("alias", alias);
                return dbMap;
            }).collect(Collectors.toList());

            model.addAttribute("databases", mergedDatabases);
        });
        return "connection-details";
    }

    @PostMapping("/{id}/db/{dbIndex}/alias")
    public String updateDbAlias(@PathVariable String id, @PathVariable int dbIndex, @RequestParam String alias) throws IOException {
        Connection connection = connectionRegistry.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + id));

        List<dev.tbyte.springredisclient.model.Database> databases = connection.getDatabases();
        if (databases == null) {
            databases = new java.util.ArrayList<>();
            connection.setDatabases(databases);
        }

        java.util.Optional<dev.tbyte.springredisclient.model.Database> dbOptional = databases.stream()
                .filter(db -> db.getIndex() == dbIndex)
                .findFirst();

        if (dbOptional.isPresent()) {
            dbOptional.get().setAlias(alias);
        } else {
            databases.add(new dev.tbyte.springredisclient.model.Database(dbIndex, alias));
        }

        connectionRegistry.save(connection);
        return "redirect:/connections/" + id;
    }

    @GetMapping("/new")
    public String newConnectionForm(Model model) {
        model.addAttribute("connection", new Connection());
        return "connection-form";
    }

    @PostMapping("/save")
    public String saveConnection(@ModelAttribute Connection connection) throws IOException {
        if (connection.getId() == null || connection.getId().isEmpty()) {
            connection.setId(UUID.randomUUID().toString());
        }
        connectionRegistry.save(connection);
        return "redirect:/";
    }

    @GetMapping("/{id}/edit")
    public String editConnectionForm(@PathVariable String id, Model model) {
        connectionRegistry.findById(id).ifPresent(connection -> model.addAttribute("connection", connection));
        return "connection-form";
    }

    @PostMapping("/{id}/delete")
    public String deleteConnection(@PathVariable String id) throws IOException {
        connectionRegistry.deleteById(id);
        return "redirect:/";
    }

    @PostMapping("/test")
    @ResponseBody
    public Map<String, Object> testConnection(@ModelAttribute Connection connection) {
        try {
            String result = redisService.testConnection(connection);
            return Map.of("success", true, "message", result);
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }
}