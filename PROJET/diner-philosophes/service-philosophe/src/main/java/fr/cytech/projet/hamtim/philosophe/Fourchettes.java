package fr.cytech.projet.hamtim.philosophe;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Comment le philosophe obtient ses fourchettes. Une implémentation par partie du sujet, choisie par philo.mode :
 * GATES (1), NAIF (2), PAIRE (3.1 et 3.2), JETONS (3.3), ZOOKEEPER (3.4).
 */
public interface Fourchettes {

    /** Bloque jusqu'à obtenir les fourchettes ; renvoie leurs numéros (liste vide pour les philosophes gâtés). */
    List<Integer> prendre() throws InterruptedException;

    void rendre();

    /**
     * Règle d'attribution des parties 3.3 et 3.4 : à chaque repas, Pi demande sa fourchette Fi et une deuxième
     * fourchette tirée au hasard parmi les autres (aucune contrainte de voisinage). Renvoyées dans l'ordre croissant.
     */
    static List<Integer> tirer(int id, int n) {
        int autre = (id + 1 + ThreadLocalRandom.current().nextInt(n - 1)) % n;
        return List.of(Math.min(id, autre), Math.max(id, autre));
    }
}
