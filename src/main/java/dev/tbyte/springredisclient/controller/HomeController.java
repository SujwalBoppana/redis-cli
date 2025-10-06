package dev.tbyte.springredisclient.controller;

import dev.tbyte.springredisclient.service.ConnectionRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ConnectionRegistry connectionRegistry;

    public HomeController(ConnectionRegistry connectionRegistry) {
        this.connectionRegistry = connectionRegistry;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("connections", connectionRegistry.findAll());
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }
}