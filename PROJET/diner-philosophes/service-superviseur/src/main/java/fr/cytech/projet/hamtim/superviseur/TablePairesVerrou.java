package fr.cytech.projet.hamtim.superviseur;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Partie 3.2 : même algorithme que {@link TablePaires}, mais « vérifier puis réserver » devient une section critique.
 * Un seul thread à la fois l'exécute : entre la vérification et la réservation, aucun autre ne peut modifier l'état.
 */
public class TablePairesVerrou extends TablePaires {

    private final ReentrantLock verrou = new ReentrantLock();

    public TablePairesVerrou(int n, long fenetreMs) {
        super(n, fenetreMs);
    }

    @Override
    public boolean demander(int p) {
        verrou.lock();
        try {
            return super.demander(p);
        } finally {
            verrou.unlock();          // toujours relâché, même si une exception est levée
        }
    }

    @Override
    public void liberer(int p) {
        verrou.lock();
        try {
            super.liberer(p);
        } finally {
            verrou.unlock();
        }
    }

    @Override
    public List<Integer> etat() {
        verrou.lock();
        try {
            return super.etat();
        } finally {
            verrou.unlock();
        }
    }
}
