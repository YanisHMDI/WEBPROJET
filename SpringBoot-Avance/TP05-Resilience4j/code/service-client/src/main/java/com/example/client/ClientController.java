package com.example.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
public class ClientController {

    /**
     * Latence simulée (section 8 du sujet). Au lieu de modifier le code avec Thread.sleep(10000),
     * on la règle au lancement (--client.latence=10s) ou à chaud : POST /admin/latence?ms=10000
     */
    private volatile Duration latence;

    public ClientController(@Value("${client.latence:0s}") Duration latence) {
        this.latence = latence;
    }

    @GetMapping("/clients/{id}")
    public Client getClient(@PathVariable Long id) throws InterruptedException {
        Thread.sleep(latence.toMillis());
        return new Client(id, "Alice");
    }

    @PostMapping("/admin/latence")
    public Map<String, Long> changerLatence(@RequestParam long ms) {
        latence = Duration.ofMillis(ms);
        return Map.of("latenceMs", ms);
    }
}
