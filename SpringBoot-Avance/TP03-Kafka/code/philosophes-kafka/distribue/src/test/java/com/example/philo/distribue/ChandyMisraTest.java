package com.example.philo.distribue;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ChandyMisraTest {

    @Test
    void auDepartLaFourchetteEstChezLeVoisinDePlusPetitNumero() throws Exception {
        List<Message> envoyes = new ArrayList<>();
        ChandyMisra p0 = new ChandyMisra(0, 5, "t", envoyes::add);
        // P0 a F0 (voisin P4) et F1 (voisin P1) : il mange sans rien demander
        p0.avoirFaim();
        assertThat(envoyes).isEmpty();
    }

    @Test
    void uneFourchetteSaleEstDonneePuisRedemandee() {
        List<Message> envoyes = new ArrayList<>();
        ChandyMisra p0 = new ChandyMisra(0, 5, "t", envoyes::add);
        p0.recevoir(new Message("t", 1, 0, "REQUETE", 1));     // P0 réfléchit, F1 est sale : il la donne
        assertThat(envoyes).containsExactly(new Message("t", 0, 1, "FOURCHETTE", 1));
    }

    @Test
    void lesMessagesDUneAutrePartieSontIgnores() {
        List<Message> envoyes = new ArrayList<>();
        ChandyMisra p0 = new ChandyMisra(0, 5, "t", envoyes::add);
        p0.recevoir(new Message("ancienne", 1, 0, "REQUETE", 1));
        assertThat(envoyes).isEmpty();
    }

    /**
     * 5 philosophes reliés par un faux réseau asynchrone (un thread de livraison) :
     * jamais deux voisins à table, et tout le monde mange tous ses repas.
     */
    @RepeatedTest(3)
    void simulationDeCinqPhilosophes() throws Exception {
        int n = 5, repas = 100;
        ExecutorService reseau = Executors.newSingleThreadExecutor();
        ChandyMisra[] philos = new ChandyMisra[n];
        for (int i = 0; i < n; i++) {
            philos[i] = new ChandyMisra(i, n, "t", m -> reseau.submit(() -> philos[m.a()].recevoir(m)));
        }
        AtomicInteger[] aTable = new AtomicInteger[n];
        for (int i = 0; i < n; i++) aTable[i] = new AtomicInteger();
        AtomicInteger violations = new AtomicInteger();
        AtomicInteger repasPris = new AtomicInteger();
        ExecutorService tables = Executors.newFixedThreadPool(n);
        for (int i = 0; i < n; i++) {
            int id = i;
            tables.submit(() -> {
                for (int r = 0; r < repas; r++) {
                    philos[id].avoirFaim();
                    aTable[id].incrementAndGet();
                    if (aTable[(id + 1) % n].get() > 0 || aTable[(id - 1 + n) % n].get() > 0) violations.incrementAndGet();
                    repasPris.incrementAndGet();
                    aTable[id].decrementAndGet();
                    philos[id].finirRepas();
                }
                return null;
            });
        }
        tables.shutdown();
        assertThat(tables.awaitTermination(30, TimeUnit.SECONDS)).as("pas d'interblocage").isTrue();
        reseau.shutdown();
        assertThat(violations.get()).isZero();
        assertThat(repasPris.get()).isEqualTo(n * repas);
    }
}
