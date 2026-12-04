package com.example.clients;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ClientsController {

    private final CommandesParClient compteurs;

    public ClientsController(CommandesParClient compteurs) {
        this.compteurs = compteurs;
    }

    /** {"1":3,"2":1} : nombre de commandes par client reçues par CETTE instance */
    @GetMapping("/clients/commandes")
    public Map<Long, Long> commandesParClient() {
        return compteurs.tous();
    }
}
