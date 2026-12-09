package fr.cytech.projet.hamtim.moniteur;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class MoniteurTest {

    Moniteur moniteur = new Moniteur();

    static Evenement ev(int p, String type, long horloge, Integer... fourchettes) {
        return new Evenement(p, type, horloge, List.of(fourchettes), "JETONS");
    }

    @Test
    void unRepasMetAJourLEtatEtLeNombreDeRepas() {
        moniteur.recevoir(ev(0, "HUNGRY", 1));
        moniteur.recevoir(ev(0, "EATING", 2, 0, 1));
        assertThat(moniteur.philosophes().get(0).libelle()).isEqualTo("mange");
        assertThat(moniteur.philosophes().get(0).texteFourchettes()).isEqualTo("F0 F1");

        moniteur.recevoir(ev(0, "DONE", 3, 0, 1));

        Moniteur.VuePhilosophe p0 = moniteur.philosophes().get(0);
        assertThat(p0.repas()).isEqualTo(1);
        assertThat(p0.libelle()).isEqualTo("pense");
        assertThat(p0.fourchettes()).isEmpty();
    }

    @Test
    void deuxPhilosophesAvecLaMemeFourchetteFontUnConflit() {
        moniteur.recevoir(ev(0, "EATING", 2, 0, 1));
        moniteur.recevoir(ev(1, "EATING", 2, 1, 2));
        assertThat(moniteur.conflits()).containsExactly(new Moniteur.Conflit(1, 0, 1, 2));
    }

    @Test
    void pasDeConflitQuandLaFourchetteAEteRendue() {
        moniteur.recevoir(ev(0, "EATING", 2, 0, 1));
        moniteur.recevoir(ev(0, "DONE", 3, 0, 1));
        moniteur.recevoir(ev(1, "EATING", 5, 1, 2));
        assertThat(moniteur.conflits()).isEmpty();
    }

    /** Partie 1 : les philosophes gâtés mangent ensemble sans fourchette, ce n'est pas un conflit. */
    @Test
    void lesPhilosophesGatesMangentEnsemble() {
        moniteur.recevoir(new Evenement(0, "EATING", 2, List.of(), "GATES"));
        moniteur.recevoir(new Evenement(1, "EATING", 2, List.of(), "GATES"));
        assertThat(moniteur.philosophes()).extracting(Moniteur.VuePhilosophe::libelle).containsExactly("mange", "mange");
        assertThat(moniteur.conflits()).isEmpty();
    }

    /** Les événements arrivent dans n'importe quel ordre ; l'historique est rangé par horloge de Lamport. */
    @Test
    void lHistoriqueEstReconstruitAvecLesHorlogesDeLamport() {
        moniteur.recevoir(ev(1, "HUNGRY", 5));
        moniteur.recevoir(ev(2, "HUNGRY", 3));
        moniteur.recevoir(ev(0, "HUNGRY", 3));
        moniteur.recevoir(ev(0, "EATING", 4, 0, 1));
        assertThat(moniteur.historique()).extracting(Evenement::horloge, Evenement::philosophe)
                .containsExactly(tuple(3L, 0), tuple(3L, 2), tuple(4L, 0), tuple(5L, 1));
    }
}
