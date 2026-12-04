package com.example.philo.philosophe;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PhilosopheTest {

    /** Faux superviseur : refuse la première demande de chaque repas, puis accepte. */
    static class FauxSuperviseur implements Superviseur {
        final List<String> appels = new ArrayList<>();
        boolean refuser = true;

        public boolean demander(int p) {
            appels.add("demande");
            refuser = !refuser;
            return refuser;
        }

        public void liberer(int p) {
            appels.add("liberation");
        }

        public void fin(int p) {
            appels.add("fin");
        }
    }

    @Test
    void mangeLeNombreDeFoisPrevuPuisTermine() throws Exception {
        FauxSuperviseur superviseur = new FauxSuperviseur();
        new Philosophe(2, 2, 0, superviseur).vivre();
        assertThat(superviseur.appels).containsExactly(
                "demande", "demande", "liberation",
                "demande", "demande", "liberation",
                "fin");
    }
}
