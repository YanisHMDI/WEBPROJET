package fr.cytech.projet.hamtim.superviseur;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Partie 2 : jeu de tests qui recense les failles du superviseur naïf.
 * Chaque test « faille » RÉUSSIT quand la faille est présente : il documente un comportement incorrect.
 */
class TableNaiveTest {

    static final int N = 5;

    static int gauche(int p) {
        return p;
    }

    static int droite(int p) {
        return (p + 1) % N;
    }

    @Test
    void fonctionnementNormal() {
        TableNaive table = new TableNaive(N);
        assertThat(table.disponible(1)).isTrue();
        table.prendre(1, 0);
        assertThat(table.disponible(1)).isFalse();
        table.liberer(1, 0);
        assertThat(table.disponible(1)).isTrue();
    }

    /** Faille 1 — interblocage : chacun a pris sa fourchette gauche, plus personne ne peut obtenir sa droite. */
    @Test
    void faille1_interblocage() {
        TableNaive table = new TableNaive(N);
        for (int p = 0; p < N; p++) {
            assertThat(table.disponible(gauche(p))).isTrue();
            table.prendre(gauche(p), p);
        }
        for (int p = 0; p < N; p++) {
            assertThat(table.disponible(droite(p))).as("P%d attend F%d, tenue par son voisin", p, droite(p)).isFalse();
        }
        // attente circulaire : P0 attend P1, qui attend P2, ..., qui attend P0. Personne ne rendra sa fourchette.
    }

    /** Faille 2 — double attribution : entre « disponible ? » et « prendre », un autre philosophe a pu la prendre. */
    @Test
    void faille2_doubleAttribution() {
        TableNaive table = new TableNaive(N);
        boolean reponseP0 = table.disponible(1);    // P0 : « F1 est-elle libre ? » → oui
        boolean reponseP1 = table.disponible(1);    // P1, au même moment → oui
        table.prendre(1, 0);
        table.prendre(1, 1);                         // le superviseur ne revérifie pas
        assertThat(reponseP0).isTrue();
        assertThat(reponseP1).isTrue();
        // P0 et P1 croient tous les deux tenir F1 : ils mangent ensemble avec la même fourchette.
        assertThat(table.proprietaire(1)).isEqualTo(1);
    }

    /** Faille 3 — n'importe qui peut rendre une fourchette qu'il ne tient pas. */
    @Test
    void faille3_liberationParUnAutre() {
        TableNaive table = new TableNaive(N);
        table.prendre(1, 0);                         // P0 mange avec F1
        table.liberer(1, 2);                         // P2 rend F1 (erreur, ou requête rejouée)
        assertThat(table.disponible(1)).isTrue();    // F1 paraît libre alors que P0 l'utilise
    }

    /** Faille 4 — pas d'équité : sans file d'attente, le plus rapide gagne ; un philosophe peut attendre sans fin. */
    @Test
    void faille4_famine() {
        TableNaive table = new TableNaive(N);
        int refusPourP1 = 0;
        for (int tour = 0; tour < 100; tour++) {
            table.prendre(1, 0);                     // P0 prend F1 et mange
            if (!table.disponible(1)) {              // P1 demande pendant ce repas : refusé
                refusPourP1++;
            }
            table.liberer(1, 0);                     // P0 rend F1 et la redemande aussitôt, avant P1 :
        }                                            // rien ne donne la priorité à celui qui attend le plus
        assertThat(refusPourP1).isEqualTo(100);
    }

    /** Faille 5 — état partagé sans verrou : avec de vrais threads, tous obtiennent la même fourchette. */
    @Test
    void faille5_concurrenceSansVerrou() throws Exception {
        TableNaive table = new TableNaive(N);
        int threads = 4;
        CyclicBarrier ensemble = new CyclicBarrier(threads);
        AtomicInteger servis = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int p = 0; p < threads; p++) {
            int id = p;
            pool.submit(() -> {
                ensemble.await();                    // départ simultané
                boolean libre = table.disponible(1);
                ensemble.await();                    // tous ont posé la question avant que quiconque ne prenne
                if (libre) {
                    table.prendre(1, id);
                    servis.incrementAndGet();
                }
                return null;
            });
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        assertThat(servis.get()).as("philosophes servis avec la même fourchette F1").isEqualTo(threads);
    }
}
