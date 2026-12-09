package fr.cytech.projet.hamtim.philosophe.jetons;

import java.util.Comparator;
import java.util.List;

/** « Le philosophe veut manger avec ces deux fourchettes », datée par son horloge de Lamport. */
public record Demande(int philosophe, long horloge, List<Integer> fourchettes) {

    /** Ordre total, le même chez tous les philosophes : la plus ancienne d'abord, l'identifiant départage. */
    public static final Comparator<Demande> ORDRE =
            Comparator.comparingLong(Demande::horloge).thenComparingInt(Demande::philosophe);
}
