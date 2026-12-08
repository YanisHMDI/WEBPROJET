package com.example.philo.superviseur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class SuperviseurController {

    private static final Logger log = LoggerFactory.getLogger(SuperviseurController.class);

    private final TableNaive naive;
    private final TablePaires paires;

    public SuperviseurController(@Value("${superviseur.nombre:5}") int nombre,
                                 @Value("${superviseur.verrou:true}") boolean verrou,
                                 @Value("${superviseur.fenetre-ms:0}") long fenetreMs) {
        this.naive = new TableNaive(nombre);
        this.paires = verrou ? new TablePairesVerrou(nombre, fenetreMs) : new TablePaires(nombre, fenetreMs);
        log.info("Superviseur : {} philosophes ; deux fourchettes {} verrou (fenêtre {} ms)",
                nombre, verrou ? "avec" : "sans", fenetreMs);
    }

    // ------------------------------------------------ partie 2 : une fourchette à la fois

    @GetMapping("/naif/fourchettes/{f}")
    public boolean disponible(@PathVariable int f) {
        return naive.disponible(f);
    }

    @PostMapping("/naif/fourchettes/{f}/prendre")
    public void prendre(@PathVariable int f, @RequestParam int philosophe) {
        naive.prendre(f, philosophe);
        log.info("F{} attribuée à P{}", f, philosophe);
    }

    @PostMapping("/naif/fourchettes/{f}/liberer")
    public void liberer(@PathVariable int f, @RequestParam int philosophe) {
        naive.liberer(f, philosophe);
    }

    // ------------------------------------------------ parties 3.1 et 3.2 : les deux fourchettes ensemble

    @PostMapping("/paire/demande")
    public Map<String, Boolean> demander(@RequestParam int philosophe) {
        return Map.of("accorde", paires.demander(philosophe));
    }

    @PostMapping("/paire/liberation")
    public void libererPaire(@RequestParam int philosophe) {
        paires.liberer(philosophe);
    }

    @GetMapping("/etat")
    public Map<String, Object> etat() {
        return Map.of("naif", naive.etat(), "paires", paires.etat(), "verrou", paires instanceof TablePairesVerrou);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> mauvaiseRequete(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
