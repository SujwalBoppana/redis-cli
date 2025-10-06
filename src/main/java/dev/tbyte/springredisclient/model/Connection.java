package dev.tbyte.springredisclient.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Connection {
    private String id;
    private String name;
    private String host;
    private int port;
    private String username;
    private String password;
    private List<Database> databases;
}