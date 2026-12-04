package com.example.philo.superviseur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SuperviseurController {

    private static final Logger log = LoggerFactory.getLogger(SuperviseurController.class);

    private final Table table;

    public SuperviseurController(@Value("${philo.nombre:5}") int nombre) {
        this.table = new Table(nombre);
    }

    @PostMapping("/fourchettes/demande")
    public Map<String, Boolean> demander(@RequestParam int philosophe) {
        boolean accorde = table.demander(philosophe);
        if (accorde) {
            log.info("P{} servi : fourchettes F{} et F{}", philosophe, table.gauche(philosophe), table.droite(philosophe));
        }
        return Map.of("accorde", accorde);
    }

    @PostMapping("/fourchettes/liberation")
    public void liberer(@RequestParam int philosophe) {
        table.liberer(philosophe);
    }

    @PostMapping("/fin")
    public void fin(@RequestParam int philosophe) {
        log.info("P{} a terminé et quitte la table", philosophe);
        if (table.terminer(philosophe)) {
            log.info("Tous les philosophes ont terminé. Ordre dans lequel ils ont été servis : {}",
                    table.ordreServi().stream().map(p -> "P" + p).toList());
        }
    }

    @GetMapping("/etat")
    public Map<String, Object> etat() {
        return table.etat();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> mauvaiseRequete(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
