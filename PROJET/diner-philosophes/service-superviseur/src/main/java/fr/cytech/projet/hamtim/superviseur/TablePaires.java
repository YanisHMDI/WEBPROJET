package fr.cytech.projet.hamtim.superviseur;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Partie 3.1 : le philosophe p demande ses deux fourchettes F(p) et F(p+1) en une seule requête.
 * Le superviseur vérifie qu'elles sont libres, puis les réserve toutes les deux ; sinon il refuse.
 *
 * <p>Cette classe n'a <b>aucun verrou</b>. Le serveur web traite les requêtes sur plusieurs threads : deux threads
 * peuvent vérifier en même temps, voir la même fourchette libre et la réserver tous les deux. La pause réglable
 * {@code fenetreMs} entre la vérification et la réservation élargit cette fenêtre pour rendre le problème visible.</p>
 *
 * <p>Partie 3.2 : {@link TablePairesVerrou} exécute le même code dans une section critique.</p>
 */
public class TablePaires {

    private final int n;
    private final Integer[] proprietaire;      // fourchette -> philosophe qui la tient (null : libre)
    private final long fenetreMs;

    public TablePaires(int n, long fenetreMs) {
        if (n < 2) {
            throw new IllegalArgumentException("il faut au moins 2 philosophes");
        }
        this.n = n;
        this.proprietaire = new Integer[n];
        this.fenetreMs = fenetreMs;
    }

    public int gauche(int p) {
        return p;
    }

    public int droite(int p) {
        return (p + 1) % n;
    }

    /** @return true si p a obtenu ses deux fourchettes (il peut manger). */
    public boolean demander(int p) {
        verifier(p);
        int g = gauche(p);
        int d = droite(p);
        if (Objects.equals(proprietaire[g], p) && Objects.equals(proprietaire[d], p)) {
            return true;                                            // demande répétée (réponse perdue) : déjà servi
        }
        if (proprietaire[g] != null || proprietaire[d] != null) {   // 1. vérifier F(p) et F(p+1)
            return false;                                           //    l'une est prise : refuser
        }
        pause();                                                    //    ... un autre thread peut passer ici ...
        proprietaire[g] = p;                                        // 2. réserver les deux
        proprietaire[d] = p;
        return true;
    }

    /** Rend les fourchettes de p ; seules celles qu'il tient vraiment sont libérées. */
    public void liberer(int p) {
        verifier(p);
        for (int f : new int[] {gauche(p), droite(p)}) {
            if (Objects.equals(proprietaire[f], p)) {
                proprietaire[f] = null;
            }
        }
    }

    public List<Integer> etat() {
        return Arrays.asList(proprietaire.clone());
    }

    private void pause() {
        if (fenetreMs > 0) {
            try {
                Thread.sleep(fenetreMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void verifier(int p) {
        if (p < 0 || p >= n) {
            throw new IllegalArgumentException("philosophe inconnu : " + p);
        }
    }
}
