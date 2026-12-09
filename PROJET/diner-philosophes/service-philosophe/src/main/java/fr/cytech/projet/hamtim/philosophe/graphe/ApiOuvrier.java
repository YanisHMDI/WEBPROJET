package fr.cytech.projet.hamtim.philosophe.graphe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Partie 5, côté ouvrier : chaque philosophe peut calculer sur la partie du graphe que le maître lui envoie. */
@RestController
@RequestMapping("/ouvrier")
public class ApiOuvrier {

    private final long latenceMs;
    /**
     * Accessibilité : partitions reçues, rangées par « calcul/numéro de partition » (un ouvrier peut en recevoir
     * plusieurs s'il remplace un ouvrier en panne) : successeurs de chaque nœud de la partition.
     */
    private final Map<String, Map<Integer, List<Integer>>> partitions = new ConcurrentHashMap<>();

    public ApiOuvrier(@Value("${philo.graphe.latence-ms:0}") long latenceMs) {
        this.latenceMs = latenceMs;
    }

    /** Degrés : l'ouvrier compte les degrés des nœuds de son intervalle. */
    @PostMapping("/degres")
    public int[] degres(@RequestBody TacheDegres tache) throws InterruptedException {
        simulerLatence();
        return tache.calculer();
    }

    /** Accessibilité : l'ouvrier reçoit une fois les arcs sortants des nœuds de la partition… */
    @PostMapping("/partitions/{job}/{numero}")
    public void recevoirPartition(@PathVariable String job, @PathVariable int numero, @RequestBody int[][] arcs) {
        Map<Integer, List<Integer>> successeurs = new HashMap<>();
        for (int[] a : arcs) {
            successeurs.computeIfAbsent(a[0], u -> new ArrayList<>()).add(a[1]);
        }
        partitions.put(job + "/" + numero, successeurs);
    }

    /** … puis, à chaque niveau du parcours, renvoie les successeurs des nœuds de la frontière qui sont dans la partition. */
    @PostMapping("/partitions/{job}/{numero}/successeurs")
    public int[] successeurs(@PathVariable String job, @PathVariable int numero, @RequestBody int[] frontiere)
            throws InterruptedException {
        simulerLatence();
        Map<Integer, List<Integer>> successeurs = partitions.get(job + "/" + numero);
        if (successeurs == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "partition inconnue (ouvrier redémarré ?)");
        }
        return Arrays.stream(frontiere)
                .flatMap(u -> successeurs.getOrDefault(u, List.of()).stream().mapToInt(Integer::intValue))
                .toArray();
    }

    @DeleteMapping("/partitions/{job}/{numero}")
    public void oublier(@PathVariable String job, @PathVariable int numero) {
        partitions.remove(job + "/" + numero);
    }

    /** Injection de pannes (tests, démonstration) : ouvrier qui répond en retard. */
    private void simulerLatence() throws InterruptedException {
        if (latenceMs > 0) {
            Thread.sleep(latenceMs);
        }
    }
}
