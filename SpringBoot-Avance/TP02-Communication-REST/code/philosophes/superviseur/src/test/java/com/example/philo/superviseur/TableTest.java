package com.example.philo.superviseur;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class TableTest {

    @Test
    void deuxVoisinsNePeuventPasMangerEnsemble() {
        Table table = new Table(5);
        assertThat(table.demander(0)).isTrue();      // F0 et F1
        assertThat(table.demander(2)).isTrue();      // F2 et F3 : libres
        assertThat(table.demander(1)).isFalse();     // a besoin de F1 et F2
        table.liberer(0);
        assertThat(table.demander(1)).isFalse();     // F2 tenue par P2
        table.liberer(2);
        assertThat(table.demander(1)).isTrue();
        assertThat(table.ordreServi()).containsExactly(0, 2, 1);
    }

    @Test
    void lePlusAncienEnAttentePasseDAbord() {
        Table table = new Table(5);
        table.demander(0);                           // P0 mange (F0, F1)
        assertThat(table.demander(1)).isFalse();     // P1 attend F1 (ticket ancien)
        assertThat(table.demander(2)).isFalse();     // F2 libre, mais P1 attend depuis plus longtemps
        table.liberer(0);
        assertThat(table.demander(1)).isTrue();
    }

    @Test
    void unPhilosopheNeLibereQueSesFourchettes() {
        Table table = new Table(5);
        table.demander(0);
        table.liberer(1);                            // P1 ne tient rien : ne doit rien libérer
        assertThat(table.mange(0)).isTrue();
    }

    @Test
    void finQuandTousOntTermine() {
        Table table = new Table(3);
        assertThat(table.terminer(0)).isFalse();
        assertThat(table.terminer(1)).isFalse();
        assertThat(table.terminer(2)).isTrue();
    }

    /** 5 threads, 200 repas chacun : jamais deux voisins à table, et tout le monde finit (ni blocage ni famine). */
    @RepeatedTest(3)
    void concurrence() throws Exception {
        int n = 5, repas = 200;
        Table table = new Table(n);
        AtomicInteger[] aTable = new AtomicInteger[n];
        for (int i = 0; i < n; i++) aTable[i] = new AtomicInteger();
        AtomicInteger violations = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(n);
        for (int p = 0; p < n; p++) {
            int id = p;
            pool.submit(() -> {
                for (int r = 0; r < repas; r++) {
                    while (!table.demander(id)) Thread.onSpinWait();
                    aTable[id].incrementAndGet();
                    if (aTable[(id + 1) % n].get() > 0 || aTable[(id - 1 + n) % n].get() > 0) violations.incrementAndGet();
                    aTable[id].decrementAndGet();
                    table.liberer(id);
                }
                return null;
            });
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).as("pas d'interblocage").isTrue();
        assertThat(violations.get()).isZero();
        assertThat(table.ordreServi()).hasSize(n * repas);
    }
}
