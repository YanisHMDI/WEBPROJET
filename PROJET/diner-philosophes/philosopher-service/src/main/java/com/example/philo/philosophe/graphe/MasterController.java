package com.example.philo.philosophe.graphe;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Partie 5 : n'importe quel philosophe peut jouer le Master ; les autres philosophes sont ses Workers. */
@RestController
@RequestMapping("/master")
public class MasterController {

    private final Master master;

    public MasterController(Master master) {
        this.master = master;
    }

    /** Exemple : POST /master/degres?noeuds=100000&amp;arcs=500000&amp;workers=4 */
    @PostMapping("/degres")
    public Map<String, Object> degres(@RequestParam(defaultValue = "100000") int noeuds,
                                      @RequestParam(defaultValue = "500000") int arcs,
                                      @RequestParam(defaultValue = "1") long graine,
                                      @RequestParam(defaultValue = "4") int workers) {
        return master.degres(Graphe.aleatoire(noeuds, arcs, graine), workers);
    }

    /** Exemple : POST /master/accessibilite?noeuds=100000&amp;arcs=200000&amp;source=0&amp;cible=99999 */
    @PostMapping("/accessibilite")
    public Map<String, Object> accessibilite(@RequestParam(defaultValue = "100000") int noeuds,
                                             @RequestParam(defaultValue = "200000") int arcs,
                                             @RequestParam(defaultValue = "1") long graine,
                                             @RequestParam(defaultValue = "4") int workers,
                                             @RequestParam(defaultValue = "0") int source,
                                             @RequestParam(required = false) Integer cible) {
        return master.accessibilite(Graphe.aleatoire(noeuds, arcs, graine), workers, source,
                cible != null ? cible : noeuds - 1);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> mauvaiseRequete(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
