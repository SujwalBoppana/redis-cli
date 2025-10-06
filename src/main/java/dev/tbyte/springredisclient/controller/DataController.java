package dev.tbyte.springredisclient.controller;

import dev.tbyte.springredisclient.model.Connection;
import dev.tbyte.springredisclient.service.ConnectionRegistry;
import dev.tbyte.springredisclient.service.RedisService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/connections/{connectionId}/db/{dbIndex}")
public class DataController {

    private final ConnectionRegistry connectionRegistry;
    private final RedisService redisService;

    public DataController(ConnectionRegistry connectionRegistry, RedisService redisService) {
        this.connectionRegistry = connectionRegistry;
        this.redisService = redisService;
    }

    @GetMapping("/keys")
    public String viewKeys(@PathVariable String connectionId, @PathVariable int dbIndex, @RequestParam(defaultValue = "*") String pattern, Model model) {
        Connection connection = connectionRegistry.findById(connectionId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + connectionId));
        List<String> keys = redisService.scanKeys(connection, dbIndex, pattern);
        model.addAttribute("connectionId", connectionId);
        model.addAttribute("dbIndex", dbIndex);
        model.addAttribute("keys", keys);
        model.addAttribute("pattern", pattern);
        return "database-view";
    }

    @GetMapping("/keys/{key}")
    public String viewKey(@PathVariable String connectionId, @PathVariable int dbIndex, @PathVariable String key, Model model) {
        Connection connection = connectionRegistry.findById(connectionId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + connectionId));
        Map<String, Object> keyDetails = redisService.getKeyDetails(connection, dbIndex, key);
        model.addAttribute("connectionId", connectionId);
        model.addAttribute("dbIndex", dbIndex);
        model.addAttribute("key", key);
        model.addAttribute("keyDetails", keyDetails);
        return "key-view";
    }

    @PostMapping("/keys/{key}/delete")
    public String deleteKey(@PathVariable String connectionId, @PathVariable int dbIndex, @PathVariable String key) {
        Connection connection = connectionRegistry.findById(connectionId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + connectionId));
        redisService.deleteKey(connection, dbIndex, key);
        return "redirect:/connections/" + connectionId + "/db/" + dbIndex + "/keys";
    }

    @PostMapping("/keys")
    public String addKey(@PathVariable String connectionId,
                         @PathVariable int dbIndex,
                         @RequestParam String key,
                         @RequestParam String value,
                         @RequestParam String type) {
        Connection connection = connectionRegistry.findById(connectionId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + connectionId));
        redisService.addKey(connection, dbIndex, key, value, type);
        return "redirect:/connections/" + connectionId + "/db/" + dbIndex + "/keys";
    }

    @PostMapping("/keys/{key}/value")
    public String updateValue(@PathVariable String connectionId,
                              @PathVariable int dbIndex,
                              @PathVariable String key,
                              @RequestParam Map<String, String> allRequestParams) {
        Connection connection = connectionRegistry.findById(connectionId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid connection Id:" + connectionId));
        redisService.updateValue(connection, dbIndex, key, allRequestParams);
        return "redirect:/connections/" + connectionId + "/db/" + dbIndex + "/keys/" + key;
    }
}