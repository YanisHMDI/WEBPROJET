package com.example.servicea;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ServiceARestController {

    private final String port;

    public ServiceARestController(@Value("${server.port}") String port) {
        this.port = port;
    }

    /** Le port est ajouté pour voir quelle instance répond quand il y en a plusieurs. */
    @GetMapping("/helloWorld")
    public String helloWorld() {
        return "Hello world from Service A (port " + port + ")!";
    }
}
