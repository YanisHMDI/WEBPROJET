package fr.cytech.projet.hamtim.philosophe;

import org.springframework.stereotype.Component;

/**
 * Horloge logique de Lamport du philosophe.
 * <ul>
 *   <li>événement local (HUNGRY, EATING, DONE, envoi d'un message) : h = h + 1 ;</li>
 *   <li>réception d'un message daté t : h = max(h, t) + 1.</li>
 * </ul>
 * Si un événement a précède causalement un événement b, alors h(a) &lt; h(b). Le moniteur peut donc reconstruire
 * un historique cohérent en triant les événements par (horloge, philosophe).
 */
@Component
public class HorlogeLamport {

    private long valeur;

    public synchronized long tic() {
        return ++valeur;
    }

    public synchronized long recevoir(long recue) {
        valeur = Math.max(valeur, recue) + 1;
        return valeur;
    }

    public synchronized long valeur() {
        return valeur;
    }
}
