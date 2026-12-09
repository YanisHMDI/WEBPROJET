package fr.cytech.projet.hamtim.philosophe.jetons;

import fr.cytech.projet.hamtim.philosophe.Fourchettes;
import fr.cytech.projet.hamtim.philosophe.HorlogeLamport;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Partie 3.3, tests unitaires : un seul philosophe, les autres sont simulés par un faux {@link Envoi} (Mockito). */
@ExtendWith(MockitoExtension.class)
class ProtocoleJetonsTest {

    @Mock
    Envoi envoi;

    HorlogeLamport horloge = new HorlogeLamport();

    @Test
    void auDepartPiDetientLeJetonDeFi() {
        assertThat(new ProtocoleJetons(1, 3, horloge, envoi).jetons()).containsExactly(1);
    }

    /** Diffusion : la demande, datée par l'horloge de Lamport, part vers tous les autres philosophes. */
    @Test
    void laDemandeEstDiffuseeATousAvecSonHorodatage() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 3, horloge, envoi);
        horloge.recevoir(41);                                // l'horloge est à 42

        p0.demander(List.of(0, 2));

        Demande attendue = new Demande(0, 43, List.of(0, 2));
        verify(envoi).demande(1, attendue);
        verify(envoi).demande(2, attendue);
        verifyNoMoreInteractions(envoi);                     // P0 garde F0 et attend F2
        assertThat(p0.file()).containsExactly(attendue);
    }

    /** Mémorisation : les demandes reçues sont rangées par horloge, puis par identifiant. */
    @Test
    void lesDemandesSontRangeesDeLaPlusAncienneALaPlusRecente() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 4, horloge, envoi);

        p0.recevoir(new Demande(3, 7, List.of(2, 3)));
        p0.recevoir(new Demande(2, 5, List.of(2, 3)));
        p0.recevoir(new Demande(1, 5, List.of(1, 2)));      // même horloge que P2 : le plus petit identifiant d'abord

        assertThat(p0.file()).extracting(Demande::philosophe).containsExactly(1, 2, 3);
        assertThat(horloge.valeur()).isEqualTo(10);          // Lamport : max(h, t) + 1 à chaque réception
    }

    /** Transfert : un philosophe qui n'a pas faim donne le jeton demandé. */
    @Test
    void unJetonInutiliseEstDonneAuDemandeur() {
        ProtocoleJetons p1 = new ProtocoleJetons(1, 3, horloge, envoi);

        p1.recevoir(new Demande(0, 1, List.of(0, 1)));

        verify(envoi).jeton(eq(0), argThat(j -> j.fourchette() == 1 && j.version() == 1 && j.de() == 1));
        assertThat(p1.jetons()).isEmpty();
    }

    /** Attribution et libération : on garde ses jetons pendant le repas, on les donne à la fin. */
    @Test
    void pendantLeRepasLesJetonsSontGardesPuisDonnes() throws Exception {
        ProtocoleJetons p1 = new ProtocoleJetons(1, 3, horloge, envoi);
        p1.recevoir(new Jeton(2, 1, 2, 1));                  // P2 lui a déjà donné F2

        p1.prendre(List.of(1, 2));                           // F1 et F2 : il mange sans attendre
        assertThat(p1.mange()).isTrue();
        p1.recevoir(new Demande(0, 10, List.of(0, 1)));
        verify(envoi, never()).jeton(anyInt(), any());       // pas pendant le repas

        p1.rendre();
        verify(envoi).liberation(eq(0), any());
        verify(envoi).liberation(eq(2), any());
        verify(envoi).jeton(eq(0), argThat(j -> j.fourchette() == 1));
        assertThat(p1.jetons()).containsExactly(2);          // personne n'attend F2 : il la garde
    }

    /** Équité : à la fin du repas, le jeton va à la demande la plus ancienne, pas à la première arrivée. */
    @Test
    void leJetonVaALaDemandeLaPlusAncienne() throws Exception {
        ProtocoleJetons p2 = new ProtocoleJetons(2, 3, horloge, envoi);
        p2.recevoir(new Jeton(0, 1, 0, 1));
        p2.prendre(List.of(0, 2));                           // P2 mange avec F0 et F2

        p2.recevoir(new Demande(1, 50, List.of(1, 2)));     // arrivée en premier, mais plus récente
        p2.recevoir(new Demande(0, 20, List.of(0, 2)));     // plus ancienne
        p2.rendre();

        verify(envoi).jeton(eq(0), argThat(j -> j.fourchette() == 2));
        verify(envoi).jeton(eq(0), argThat(j -> j.fourchette() == 0));
        verify(envoi, never()).jeton(eq(1), any());
    }

    /** Retransmission : un jeton reçu deux fois ne crée pas un second jeton. */
    @Test
    void unJetonRecuDeuxFoisNeCreePasDeDoublon() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 3, horloge, envoi);
        Jeton f1 = new Jeton(1, 1, 1, 3);
        p0.recevoir(f1);
        p0.recevoir(new Demande(2, 4, List.of(1, 2)));      // P2 veut F1 : P0 la lui donne (version 2)
        verify(envoi).jeton(eq(2), argThat(j -> j.fourchette() == 1 && j.version() == 2));

        p0.recevoir(f1);                                     // l'ancien message arrive une seconde fois

        assertThat(p0.jetons()).containsExactly(0);          // F1 est chez P2, nulle part ailleurs
    }

    /** Messages dans le désordre : une demande reçue après sa libération est ignorée. */
    @Test
    void uneDemandeRecueApresSaLiberationEstIgnoree() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 3, horloge, envoi);

        p0.recevoir(new Liberation(1, 6, 8));                // la libération a doublé la demande
        p0.recevoir(new Demande(1, 6, List.of(0, 1)));

        assertThat(p0.file()).isEmpty();
        verify(envoi, never()).jeton(anyInt(), any());       // F0 n'est pas envoyée pour rien
    }

    /** Une nouvelle demande d'un philosophe remplace l'ancienne (dont la libération est en retard). */
    @Test
    void uneDemandePlusRecenteRemplaceLAncienne() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 4, horloge, envoi);
        p0.recevoir(new Demande(1, 3, List.of(1, 2)));
        p0.recevoir(new Demande(1, 9, List.of(1, 3)));
        p0.recevoir(new Demande(1, 3, List.of(1, 2)));       // l'ancienne, retransmise en retard

        assertThat(p0.file()).containsExactly(new Demande(1, 9, List.of(1, 3)));
    }

    /** Traitement des erreurs : un message invalide est refusé et ne change rien. */
    @Test
    void unMessageInvalideEstRefuse() {
        ProtocoleJetons p0 = new ProtocoleJetons(0, 3, horloge, envoi);

        assertThatThrownBy(() -> p0.recevoir(new Demande(7, 1, List.of(0, 1)))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p0.recevoir(new Demande(1, 1, List.of(2, 2)))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p0.recevoir(new Jeton(9, 1, 1, 1))).isInstanceOf(IllegalArgumentException.class);

        assertThat(p0.file()).isEmpty();
        assertThat(p0.jetons()).containsExactly(0);
        verifyNoInteractions(envoi);
    }

    /**
     * Concurrence : 5 philosophes reliés par un faux réseau asynchrone (4 threads de livraison, donc des messages
     * reçus dans le désordre). Tous ont faim en même temps, 200 repas chacun : jamais une fourchette utilisée par
     * deux philosophes, et tous les repas ont lieu (pas d'interblocage).
     */
    @RepeatedTest(3)
    void cinqPhilosophesAffamesEnMemeTemps() throws Exception {
        int n = 5, repas = 200;
        ExecutorService reseau = Executors.newFixedThreadPool(4);
        ProtocoleJetons[] philos = new ProtocoleJetons[n];
        for (int i = 0; i < n; i++) {
            philos[i] = new ProtocoleJetons(i, n, new HorlogeLamport(), new Envoi() {
                public void demande(int a, Demande d) {
                    reseau.submit(() -> philos[a].recevoir(d));
                }

                public void jeton(int a, Jeton j) {
                    reseau.submit(() -> philos[a].recevoir(j));
                }

                public void liberation(int a, Liberation l) {
                    reseau.submit(() -> philos[a].recevoir(l));
                }
            });
        }
        AtomicIntegerArray mangeurs = new AtomicIntegerArray(n);     // combien mangent avec chaque fourchette
        AtomicInteger violations = new AtomicInteger();
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService tables = Executors.newFixedThreadPool(n);
        for (int i = 0; i < n; i++) {
            int id = i;
            tables.submit(() -> {
                depart.await();
                for (int r = 0; r < repas; r++) {
                    List<Integer> f = philos[id].prendre(Fourchettes.tirer(id, n));
                    f.forEach(x -> {
                        if (mangeurs.incrementAndGet(x) > 1) {
                            violations.incrementAndGet();
                        }
                    });
                    Thread.yield();
                    f.forEach(mangeurs::decrementAndGet);
                    philos[id].rendre();
                }
                return null;
            });
        }
        depart.countDown();
        tables.shutdown();
        assertThat(tables.awaitTermination(60, TimeUnit.SECONDS)).as("pas d'interblocage : tous les repas ont eu lieu").isTrue();
        reseau.shutdownNow();
        assertThat(violations.get()).isZero();
    }
}
