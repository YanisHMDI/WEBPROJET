package fr.cytech.projet.hamtim.superviseur;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TablePairesTest {

    @Test
    void lesDeuxFourchettesOuRien() {
        TablePaires table = new TablePairesVerrou(5, 0);
        assertThat(table.demander(0)).isTrue();          // F0 et F1
        assertThat(table.demander(1)).isFalse();         // F1 prise : refus, et F2 n'est pas réservée
        assertThat(table.demander(2)).isTrue();          // F2 et F3 sont libres
        table.liberer(0);
        assertThat(table.demander(1)).isFalse();         // F2 est tenue par P2
        table.liberer(2);
        assertThat(table.demander(1)).isTrue();
    }

    @Test
    void unPhilosopheNeLibereQueSesFourchettes() {
        TablePaires table = new TablePairesVerrou(5, 0);
        table.demander(0);
        table.liberer(1);                                // P1 ne tient rien : rien n'est libéré
        assertThat(table.etat()).containsExactly(0, 0, null, null, null);
    }

    @Test
    void uneDemandeRepeteeEstAccordee() {
        TablePaires table = new TablePairesVerrou(5, 0);
        assertThat(table.demander(3)).isTrue();
        assertThat(table.demander(3)).as("la réponse a pu se perdre : on ne bloque pas le philosophe").isTrue();
    }

    @Test
    void philosopheInconnu() {
        TablePaires table = new TablePairesVerrou(5, 0);
        assertThatThrownBy(() -> table.demander(7)).isInstanceOf(IllegalArgumentException.class);
    }

    /** Partie 3.1 : sans verrou, deux voisins finissent par manger en même temps avec une fourchette commune. */
    @Test
    void sansVerrou_deuxVoisinsMangentEnsemble() throws Exception {
        assertThat(simuler(new TablePaires(5, 1))).isPositive();
    }

    /** Partie 3.2 : avec le verrou (et la même fenêtre de 1 ms), jamais ; et tout le monde finit ses repas. */
    @RepeatedTest(3)
    void avecVerrou_jamaisDeuxVoisinsEnsemble() throws Exception {
        assertThat(simuler(new TablePairesVerrou(5, 1))).isZero();
    }

    /** 5 threads (un par philosophe), 100 repas chacun. Renvoie le nombre de fois où deux voisins étaient à table ensemble. */
    private int simuler(TablePaires table) throws Exception {
        int n = 5, repas = 100;
        AtomicInteger[] aTable = new AtomicInteger[n];
        for (int i = 0; i < n; i++) {
            aTable[i] = new AtomicInteger();
        }
        AtomicInteger violations = new AtomicInteger();
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(n);
        for (int p = 0; p < n; p++) {
            int id = p;
            pool.submit(() -> {
                depart.await();
                for (int r = 0; r < repas; r++) {
                    while (!table.demander(id)) {
                        Thread.yield();
                    }
                    aTable[id].incrementAndGet();
                    if (aTable[(id + 1) % n].get() > 0 || aTable[(id - 1 + n) % n].get() > 0) {
                        violations.incrementAndGet();
                    }
                    Thread.sleep(1);                     // le repas
                    aTable[id].decrementAndGet();
                    table.liberer(id);
                }
                return null;
            });
        }
        depart.countDown();                              // tous les philosophes ont faim en même temps
        pool.shutdown();
        assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).as("pas d'interblocage").isTrue();
        return violations.get();
    }
}
