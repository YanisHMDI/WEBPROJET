package fr.cytech.projet.hamtim.superviseur;

import java.util.Arrays;
import java.util.List;

/**
 * Partie 2 : superviseur naïf.
 *
 * <p>Il garde seulement « qui tient quelle fourchette » et fait ce qu'on lui demande, rien de plus :</p>
 * <ul>
 *   <li>{@link #disponible} dit si la fourchette est libre <b>à cet instant</b> ;</li>
 *   <li>{@link #prendre} attribue la fourchette, sans revérifier qu'elle est encore libre ;</li>
 *   <li>{@link #liberer} accepte la libération, sans vérifier que c'est bien le détenteur qui la rend.</li>
 * </ul>
 * <p>Aucun contrôle global (il ignore si le philosophe tient déjà l'autre fourchette) et aucun verrou.
 * Les failles qui en découlent sont recensées par {@code TableNaiveTest}.</p>
 */
public class TableNaive {

    private final Integer[] proprietaire;      // fourchette -> philosophe qui la tient (null : libre)

    public TableNaive(int n) {
        this.proprietaire = new Integer[n];
    }

    public boolean disponible(int f) {
        return proprietaire[verifier(f)] == null;
    }

    public void prendre(int f, int philosophe) {
        proprietaire[verifier(f)] = philosophe;
    }

    /** Le philosophe n'est pas vérifié : c'est une des failles de cette version. */
    public void liberer(int f, int philosophe) {
        proprietaire[verifier(f)] = null;
    }

    public Integer proprietaire(int f) {
        return proprietaire[verifier(f)];
    }

    public List<Integer> etat() {
        return Arrays.asList(proprietaire.clone());
    }

    private int verifier(int f) {
        if (f < 0 || f >= proprietaire.length) {
            throw new IllegalArgumentException("fourchette inconnue : " + f);
        }
        return f;
    }
}
