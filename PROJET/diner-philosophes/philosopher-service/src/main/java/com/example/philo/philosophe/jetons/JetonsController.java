package com.example.philo.philosophe.jetons;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Réception des messages du protocole à jetons, envoyés par les autres philosophes. */
@RestController
@RequestMapping("/jetons")
@ConditionalOnProperty(name = "philo.mode", havingValue = "JETONS")
public class JetonsController {

    private final ProtocoleJetons protocole;

    public JetonsController(ProtocoleJetons protocole) {
        this.protocole = protocole;
    }

    @PostMapping("/demande")
    public void demande(@RequestBody Demande demande) {
        protocole.recevoir(demande);
    }

    @PostMapping("/jeton")
    public void jeton(@RequestBody Jeton jeton) {
        protocole.recevoir(jeton);
    }

    @PostMapping("/liberation")
    public void liberation(@RequestBody Liberation liberation) {
        protocole.recevoir(liberation);
    }

    @GetMapping("/etat")
    public Map<String, Object> etat() {
        return protocole.etat();
    }

    /** Message invalide : 400, que Resilience4j ne retransmet pas (cela échouerait de nouveau). */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> mauvaiseRequete(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
