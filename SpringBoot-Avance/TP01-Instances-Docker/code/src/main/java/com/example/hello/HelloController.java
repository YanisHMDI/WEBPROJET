package com.example.hello;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;

@RestController
public class HelloController {

    private final int port;

    public HelloController(@Value("${server.port:8080}") int port) {
        this.port = port;
    }

    /** /hello?name=Alice → "Hello Alice!" ; sans paramètre → "Hello World!" */
    @GetMapping("/hello")
    public String hello(@RequestParam(defaultValue = "World") String name) {
        return "Hello " + name + "!";
    }

    /** Montre quelle instance a répondu : port d'écoute et nom de la machine (ou du conteneur). */
    @GetMapping("/instance")
    public Map<String, Object> instance() throws UnknownHostException {
        return Map.of(
                "port", port,
                "hote", InetAddress.getLocalHost().getHostName(),
                "pid", ProcessHandle.current().pid());
    }
}
