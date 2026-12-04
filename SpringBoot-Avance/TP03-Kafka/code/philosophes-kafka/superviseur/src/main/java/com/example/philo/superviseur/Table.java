package com.example.philo.superviseur;

import java.util.*;

/**
 * État des fourchettes. Le philosophe p utilise la fourchette p (gauche) et (p+1) mod N (droite).
 *
 * <ul>
 *   <li>Les deux fourchettes sont données <b>ensemble ou pas du tout</b> : personne ne garde une fourchette
 *       en attendant l'autre, donc pas d'attente circulaire, donc pas d'interblocage.</li>
 *   <li>Ici un seul thread (le consommateur Kafka) l'utilise ; les méthodes restent {@code synchronized}
 *       pour la lecture de l'état par d'autres threads.</li>
 *   <li>Anti-famine : chaque demande reçoit un ticket. Un philosophe n'est pas servi si un voisin
 *       (qui partage une de ses fourchettes) attend depuis plus longtemps. Le plus ancien finit
 *       toujours par manger.</li>
 * </ul>
 */
public class Table {

    private final int n;
    private final Integer[] proprietaire;               // fourchette -> philosophe qui la tient
    private final Map<Integer, Long> tickets = new HashMap<>();
    private long prochainTicket;
    private final List<Integer> ordreServi = new ArrayList<>();
    private final Set<Integer> termines = new TreeSet<>();

    public Table(int n) {
        if (n < 2) {
            throw new IllegalArgumentException("il faut au moins 2 philosophes");
        }
        this.n = n;
        this.proprietaire = new Integer[n];
    }

    public int gauche(int p) {
        return p;
    }

    public int droite(int p) {
        return (p + 1) % n;
    }

    /** @return true si le philosophe a obtenu ses deux fourchettes (il peut manger). */
    public synchronized boolean demander(int p) {
        verifier(p);
        if (mange(p)) {
            return true; // demande répétée (réponse perdue) : on ne sert pas deux fois
        }
        long ticket = tickets.computeIfAbsent(p, k -> prochainTicket++);
        if (proprietaire[gauche(p)] != null || proprietaire[droite(p)] != null) {
            return false;
        }
        for (int voisin : new int[] {(p - 1 + n) % n, (p + 1) % n}) {
            Long autre = tickets.get(voisin);
            if (autre != null && autre < ticket) {
                return false; // un voisin attend depuis plus longtemps : il passe d'abord
            }
        }
        proprietaire[gauche(p)] = p;
        proprietaire[droite(p)] = p;
        tickets.remove(p);
        ordreServi.add(p);
        return true;
    }

    /** Rend les fourchettes ; seules celles que p tient vraiment sont libérées. */
    public synchronized void liberer(int p) {
        verifier(p);
        for (int f : new int[] {gauche(p), droite(p)}) {
            if (Objects.equals(proprietaire[f], p)) {
                proprietaire[f] = null;
            }
        }
    }

    /** @return true quand tous les philosophes ont terminé. */
    public synchronized boolean terminer(int p) {
        verifier(p);
        liberer(p);
        tickets.remove(p);
        termines.add(p);
        return termines.size() == n;
    }

    public synchronized boolean mange(int p) {
        return Objects.equals(proprietaire[gauche(p)], p) && Objects.equals(proprietaire[droite(p)], p);
    }

    /** Philosophes qui attendent, du plus ancien au plus récent. */
    public synchronized List<Integer> enAttente() {
        return tickets.entrySet().stream().sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).toList();
    }

    public synchronized List<Integer> ordreServi() {
        return List.copyOf(ordreServi);
    }

    public synchronized Map<String, Object> etat() {
        return Map.of(
                "fourchettes", Arrays.asList(proprietaire.clone()),
                "enAttente", new TreeMap<>(tickets).keySet(),
                "ordreServi", List.copyOf(ordreServi),
                "termines", List.copyOf(termines));
    }

    private void verifier(int p) {
        if (p < 0 || p >= n) {
            throw new IllegalArgumentException("philosophe inconnu : " + p);
        }
    }
}
