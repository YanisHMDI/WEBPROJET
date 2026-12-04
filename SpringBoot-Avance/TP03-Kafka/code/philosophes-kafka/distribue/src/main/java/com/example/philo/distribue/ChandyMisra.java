package com.example.philo.distribue;

import java.util.function.Consumer;

/**
 * Algorithme de Chandy–Misra pour UN philosophe (sans superviseur).
 *
 * <p>Chaque fourchette est partagée par deux voisins et n'existe qu'en un exemplaire : elle est chez l'un
 * ou en transit vers l'autre. Elle est « sale » après un repas et « propre » quand on vient de la recevoir.
 * Pour chaque fourchette, un « jeton de requête » est chez celui des deux qui ne l'a pas : il permet de la demander.</p>
 *
 * <ul>
 *   <li>Affamé : on envoie une REQUETE pour chaque fourchette manquante dont on a le jeton.</li>
 *   <li>REQUETE reçue : si la fourchette est sale et qu'on ne mange pas, on la nettoie et on la donne
 *       (et on la redemande aussitôt si on a faim). Si elle est propre ou qu'on mange, on garde la demande pour plus tard.</li>
 *   <li>Après le repas : les fourchettes deviennent sales, on sert les demandes en attente.</li>
 * </ul>
 *
 * <p>Au départ, chaque fourchette est chez le voisin de plus petit numéro, sale. Le graphe « qui a priorité sur qui »
 * n'a pas de cycle → pas d'interblocage. Un philosophe qui vient de manger cède ses fourchettes sales → pas de famine.</p>
 */
public class ChandyMisra {

    enum Etat { REFLECHIT, AFFAME, MANGE }

    private final int id;
    private final int n;
    private final Consumer<Message> envoi;
    private final String partie;

    private final int[] fourchettes;        // [gauche, droite]
    private final int[] voisins;            // voisin qui partage chaque fourchette
    private final boolean[] possede = new boolean[2];
    private final boolean[] sale = new boolean[2];
    private final boolean[] jeton = new boolean[2];
    private Etat etat = Etat.REFLECHIT;
    private int messagesEnvoyes;

    public ChandyMisra(int id, int n, String partie, Consumer<Message> envoi) {
        if (n < 3) {
            throw new IllegalArgumentException("il faut au moins 3 philosophes");
        }
        this.id = id;
        this.n = n;
        this.partie = partie;
        this.envoi = envoi;
        this.fourchettes = new int[] {id, (id + 1) % n};
        this.voisins = new int[] {(id - 1 + n) % n, (id + 1) % n};
        for (int i = 0; i < 2; i++) {
            boolean jeLAi = id < voisins[i];
            possede[i] = jeLAi;
            sale[i] = jeLAi;
            jeton[i] = !jeLAi;
        }
    }

    /** Bloque jusqu'à posséder les deux fourchettes. */
    public synchronized void avoirFaim() throws InterruptedException {
        etat = Etat.AFFAME;
        for (int i = 0; i < 2; i++) {
            demanderSiPossible(i);
        }
        while (!(possede[0] && possede[1])) {
            wait();
        }
        etat = Etat.MANGE;
    }

    public synchronized void finirRepas() {
        etat = Etat.REFLECHIT;
        for (int i = 0; i < 2; i++) {
            sale[i] = true;
            if (jeton[i] && possede[i]) {
                donner(i); // un voisin l'avait demandée pendant le repas
            }
        }
    }

    public synchronized void recevoir(Message m) {
        if (!partie.equals(m.partie()) || m.a() != id) {
            return;
        }
        int i = index(m.fourchette());
        switch (m.type()) {
            case "REQUETE" -> {
                jeton[i] = true;
                if (possede[i] && sale[i] && etat != Etat.MANGE) {
                    donner(i);
                    if (etat == Etat.AFFAME) {
                        demanderSiPossible(i);
                    }
                }
            }
            case "FOURCHETTE" -> {
                possede[i] = true;
                sale[i] = false;
                notifyAll();
            }
            default -> {
            }
        }
    }

    private void demanderSiPossible(int i) {
        if (!possede[i] && jeton[i]) {
            jeton[i] = false;
            envoyer(voisins[i], "REQUETE", fourchettes[i]);
        }
    }

    private void donner(int i) {
        possede[i] = false;
        sale[i] = false;
        envoyer(voisins[i], "FOURCHETTE", fourchettes[i]);
    }

    private void envoyer(int a, String type, int fourchette) {
        messagesEnvoyes++;
        envoi.accept(new Message(partie, id, a, type, fourchette));
    }

    private int index(int fourchette) {
        if (fourchette == fourchettes[0]) {
            return 0;
        }
        if (fourchette == fourchettes[1]) {
            return 1;
        }
        throw new IllegalArgumentException("P" + id + " n'utilise pas F" + fourchette);
    }

    public int gauche() {
        return fourchettes[0];
    }

    public int droite() {
        return fourchettes[1];
    }

    public synchronized int messagesEnvoyes() {
        return messagesEnvoyes;
    }
}
