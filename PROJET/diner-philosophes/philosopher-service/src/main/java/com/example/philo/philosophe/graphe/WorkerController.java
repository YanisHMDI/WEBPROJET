package com.example.philo.philosophe.graphe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Partie 5, côté Worker : chaque philosophe peut calculer sur la partie du graphe que le Master lui envoie. */
@RestController
@RequestMapping("/worker")
public class WorkerController {

    private final long latenceMs;
    /**
     * Accessibilité : partitions reçues, rangées par « calcul/numéro de partition » (un Worker peut en recevoir
     * plusieurs s'il remplace un Worker en panne) : successeurs de chaque nœud de la partition.
     */
    private final Map<String, Map<Integer, List<Integer>>> partitions = new ConcurrentHashMap<>();

    public WorkerController(@Value("${philo.graphe.latence-ms:0}") long latenceMs) {
        this.latenceMs = latenceMs;
    }

    /** Degrés : le Worker compte les degrés des nœuds de son intervalle. */
    @PostMapping("/degres")
    public int[] degres(@RequestBody TacheDegres tache) throws InterruptedException {
        simulerLatence();
        return tache.calculer();
    }

    /** Accessibilité : le Worker reçoit une fois les arcs sortants des nœuds de la partition… */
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
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "partition inconnue (Worker redémarré ?)");
        }
        return Arrays.stream(frontiere)
                .flatMap(u -> successeurs.getOrDefault(u, List.of()).stream().mapToInt(Integer::intValue))
                .toArray();
    }

    @DeleteMapping("/partitions/{job}/{numero}")
    public void oublier(@PathVariable String job, @PathVariable int numero) {
        partitions.remove(job + "/" + numero);
    }

    /** Injection de pannes (tests, démonstration) : Worker qui répond en retard. */
    private void simulerLatence() throws InterruptedException {
        if (latenceMs > 0) {
            Thread.sleep(latenceMs);
        }
    }
}
