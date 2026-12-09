package fr.cytech.projet.hamtim.philosophe;

import java.util.List;

/**
 * Événement envoyé au moniteur.
 * type : HUNGRY, EATING ou DONE ; horloge : horloge de Lamport du philosophe au moment de l'événement ;
 * fourchettes : celles avec lesquelles il mange (EATING, DONE) ; mode : la partie du sujet qui tourne.
 */
public record Evenement(int philosophe, String type, long horloge, List<Integer> fourchettes, String mode) {
}
