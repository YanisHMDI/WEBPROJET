package fr.cytech.projet.hamtim.moniteur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Reçoit les événements des philosophes (Kafka) et en tire :
 * l'état de chaque philosophe, l'historique reconstruit grâce aux horloges de Lamport, et les conflits
 * (une fourchette utilisée par deux philosophes en même temps).
 */
@Service
public class Moniteur {

    private static final Logger log = LoggerFactory.getLogger(Moniteur.class);
    static final int HISTORIQUE_MAX = 1000;

    /** Ce que le tableau de bord affiche pour un philosophe. */
    public record VuePhilosophe(int id, String etat, int repas, List<Integer> fourchettes, long horloge) {

        public String libelle() {
            return switch (etat) {
                case "HUNGRY" -> "a faim";
                case "EATING" -> "mange";
                default -> "pense";
            };
        }

        public String texteFourchettes() {
            return fourchettes.stream().map(f -> "F" + f).collect(Collectors.joining(" "));
        }
    }

    /** P{premier} mangeait encore avec F{fourchette} quand P{second} a commencé à manger avec. */
    public record Conflit(int fourchette, int premier, int second, long horloge) {
    }

    private final Map<Integer, VuePhilosophe> philosophes = new TreeMap<>();
    private final Deque<Evenement> historique = new ArrayDeque<>();
    private final Map<Integer, Integer> mangeurs = new HashMap<>();     // fourchette -> philosophe qui mange avec
    private final List<Conflit> conflits = new ArrayList<>();
    private long recus;
    private String mode = "";

    /** Les événements arrivent dans l'ordre où ils ont été écrits dans le topic (une seule partition). */
    @KafkaListener(topics = ApplicationMoniteur.TOPIC)
    public synchronized void recevoir(Evenement e) {
        recus++;
        mode = e.mode();
        historique.addLast(e);
        if (historique.size() > HISTORIQUE_MAX) {
            historique.removeFirst();
        }
        int p = e.philosophe();
        int repas = philosophes.containsKey(p) ? philosophes.get(p).repas() : 0;
        List<Integer> tenues = List.of();
        switch (e.type()) {
            case "EATING" -> {
                tenues = e.fourchettes();
                for (int f : e.fourchettes()) {
                    Integer autre = mangeurs.put(f, p);
                    if (autre != null && autre != p) {
                        conflits.add(new Conflit(f, autre, p, e.horloge()));
                        log.warn("CONFLIT : F{} utilisée en même temps par P{} et P{}", f, autre, p);
                    }
                }
            }
            case "DONE" -> {
                repas++;
                mangeurs.values().removeIf(q -> q == p);
            }
            default -> mangeurs.values().removeIf(q -> q == p);     // un philosophe qui a faim ne mange pas
        }
        philosophes.put(p, new VuePhilosophe(p, e.type(), repas, tenues, e.horloge()));
    }

    public synchronized List<VuePhilosophe> philosophes() {
        return List.copyOf(philosophes.values());
    }

    public synchronized List<Conflit> conflits() {
        return List.copyOf(conflits);
    }

    /** Historique reconstruit : trié par horloge de Lamport, l'identifiant départageant les égalités. */
    public synchronized List<Evenement> historique() {
        return historique.stream()
                .sorted(Comparator.comparingLong(Evenement::horloge).thenComparingInt(Evenement::philosophe))
                .toList();
    }

    public synchronized long recus() {
        return recus;
    }

    public synchronized String mode() {
        return mode;
    }
}
