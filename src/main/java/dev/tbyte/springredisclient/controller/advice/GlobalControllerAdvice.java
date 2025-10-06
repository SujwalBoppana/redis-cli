package dev.tbyte.springredisclient.controller.advice;

import dev.tbyte.springredisclient.model.Connection;
import dev.tbyte.springredisclient.service.ConnectionRegistry;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final ConnectionRegistry connectionRegistry;

    public GlobalControllerAdvice(ConnectionRegistry connectionRegistry) {
        this.connectionRegistry = connectionRegistry;
    }

    @ModelAttribute("connections")
    public List<Connection> addConnectionsToModel() {
        return connectionRegistry.findAll();
    }
}