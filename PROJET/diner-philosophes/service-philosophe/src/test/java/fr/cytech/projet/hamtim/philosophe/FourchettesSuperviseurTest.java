package fr.cytech.projet.hamtim.philosophe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** Parties 2, 3.1 et 3.2, côté philosophe : le superviseur est simulé avec Mockito. */
@ExtendWith(MockitoExtension.class)
class FourchettesSuperviseurTest {

    @Mock
    ClientSuperviseur superviseur;

    /** Partie 2 : la gauche puis la droite, en redemandant tant que la fourchette n'est pas libre. */
    @Test
    void naif_laGauchePuisLaDroite() throws Exception {
        when(superviseur.disponible(3)).thenReturn(true);
        when(superviseur.disponible(4)).thenReturn(false, false, true);
        FourchettesNaives fourchettes = new FourchettesNaives(superviseur, 3, 5);

        assertThat(fourchettes.prendre()).containsExactly(3, 4);

        InOrder ordre = inOrder(superviseur);
        ordre.verify(superviseur).disponible(3);
        ordre.verify(superviseur).prendre(3, 3);
        ordre.verify(superviseur, times(3)).disponible(4);   // il attend F4 en gardant F3
        ordre.verify(superviseur).prendre(4, 3);
        fourchettes.rendre();
        verify(superviseur).liberer(3, 3);
        verify(superviseur).liberer(4, 3);
    }

    /** Parties 3.1 et 3.2 : une seule demande pour les deux fourchettes, répétée tant qu'elle est refusée. */
    @Test
    void paire_onRedemandeTantQueCestRefuse() throws Exception {
        when(superviseur.demanderPaire(4)).thenReturn(false, true);
        FourchettesParPaire fourchettes = new FourchettesParPaire(superviseur, 4, 5);

        assertThat(fourchettes.prendre()).containsExactly(4, 0);

        verify(superviseur, times(2)).demanderPaire(4);
        fourchettes.rendre();
        verify(superviseur).libererPaire(4);
    }
}
