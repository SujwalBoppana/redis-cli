package dev.tbyte.springredisclient.controller;

import dev.tbyte.springredisclient.service.ConnectionRegistry;
import dev.tbyte.springredisclient.service.RedisService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/connections/{connectionId}")
public class DashboardController {

    private final ConnectionRegistry connectionRegistry;
    private final RedisService redisService;

    public DashboardController(ConnectionRegistry connectionRegistry, RedisService redisService) {
        this.connectionRegistry = connectionRegistry;
        this.redisService = redisService;
    }

    @GetMapping("/dashboard")
    public String viewDashboard(@PathVariable String connectionId, Model model) {
        connectionRegistry.findById(connectionId).ifPresent(connection -> {
            model.addAttribute("connection", connection);
            Map<String, String> serverInfo = redisService.getServerInfo(connection);
            model.addAttribute("serverInfo", serverInfo);
        });
        return "dashboard";
    }

    @GetMapping("/dashboard/metrics")
    @ResponseBody
    public Map<String, String> getMetrics(@PathVariable String connectionId) {
        return connectionRegistry.findById(connectionId)
                .map(redisService::getServerInfo)
                .orElse(Map.of());
    }
}