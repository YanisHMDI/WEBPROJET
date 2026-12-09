package fr.cytech.projet.hamtim.philosophe.graphe;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Partie 5 : n'importe quel philosophe peut jouer le maître ; les autres philosophes sont ses ouvriers. */
@RestController
@RequestMapping("/maitre")
public class ApiMaitre {

    private final Maitre maitre;

    public ApiMaitre(Maitre maitre) {
        this.maitre = maitre;
    }

    /** Exemple : POST /maitre/degres?noeuds=100000&amp;arcs=500000&amp;ouvriers=4 */
    @PostMapping("/degres")
    public Map<String, Object> degres(@RequestParam(defaultValue = "100000") int noeuds,
                                      @RequestParam(defaultValue = "500000") int arcs,
                                      @RequestParam(defaultValue = "1") long graine,
                                      @RequestParam(defaultValue = "4") int ouvriers) {
        return maitre.degres(Graphe.aleatoire(noeuds, arcs, graine), ouvriers);
    }

    /** Exemple : POST /maitre/accessibilite?noeuds=100000&amp;arcs=200000&amp;source=0&amp;cible=99999 */
    @PostMapping("/accessibilite")
    public Map<String, Object> accessibilite(@RequestParam(defaultValue = "100000") int noeuds,
                                             @RequestParam(defaultValue = "200000") int arcs,
                                             @RequestParam(defaultValue = "1") long graine,
                                             @RequestParam(defaultValue = "4") int ouvriers,
                                             @RequestParam(defaultValue = "0") int source,
                                             @RequestParam(required = false) Integer cible) {
        return maitre.accessibilite(Graphe.aleatoire(noeuds, arcs, graine), ouvriers, source,
                cible != null ? cible : noeuds - 1);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> mauvaiseRequete(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
