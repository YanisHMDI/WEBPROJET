package fr.cytech.projet.hamtim.moniteur;

import java.util.List;
import java.util.stream.Collectors;

/** Événement reçu d'un philosophe (même format que dans service-philosophe). */
public record Evenement(int philosophe, String type, long horloge, List<Integer> fourchettes, String mode) {

    public Evenement {
        fourchettes = fourchettes == null ? List.of() : List.copyOf(fourchettes);
    }

    /** « F1 F2 », pour l'affichage. */
    public String texteFourchettes() {
        return fourchettes.stream().map(f -> "F" + f).collect(Collectors.joining(" "));
    }
}
