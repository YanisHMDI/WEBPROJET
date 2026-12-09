package fr.cytech.projet.hamtim.philosophe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PhilosopheTest {

    @Mock
    Fourchettes fourchettes;
    @Mock
    EnvoiAuMoniteur moniteur;

    @Test
    void unRepasPublieHungryEatingDonePuisRendLesFourchettes() throws Exception {
        when(fourchettes.prendre()).thenReturn(List.of(1, 2));
        Philosophe p = new Philosophe(1, 0, "PAIRE", fourchettes, moniteur, new HorlogeLamport());

        p.unRepas();

        InOrder ordre = inOrder(moniteur, fourchettes);
        ordre.verify(moniteur).publier(new Evenement(1, "HUNGRY", 1, List.of(), "PAIRE"));
        ordre.verify(fourchettes).prendre();
        ordre.verify(moniteur).publier(new Evenement(1, "EATING", 2, List.of(1, 2), "PAIRE"));
        ordre.verify(moniteur).publier(new Evenement(1, "DONE", 3, List.of(1, 2), "PAIRE"));
        ordre.verify(fourchettes).rendre();          // après le DONE : le moniteur le reçoit avant le repas suivant
    }

    /** Traitement des erreurs : superviseur injoignable, le repas est abandonné mais la boucle continue. */
    @Test
    void uneErreurNArretePasLaBoucle() throws Exception {
        when(fourchettes.prendre())
                .thenThrow(new ResourceAccessException("superviseur injoignable"))
                .thenAnswer(appel -> {
                    Thread.currentThread().interrupt();   // le deuxième essai arrête la boucle (fin du test)
                    throw new InterruptedException();
                });
        Philosophe p = new Philosophe(0, 0, "PAIRE", fourchettes, moniteur, new HorlogeLamport());

        Thread boucle = new Thread(p::vivre);
        boucle.start();
        boucle.join(5000);

        assertThat(boucle.isAlive()).isFalse();
        verify(fourchettes, times(2)).prendre();     // un nouvel essai après l'erreur
        verify(fourchettes, never()).rendre();       // on ne rend pas ce qu'on n'a pas obtenu
    }
}
