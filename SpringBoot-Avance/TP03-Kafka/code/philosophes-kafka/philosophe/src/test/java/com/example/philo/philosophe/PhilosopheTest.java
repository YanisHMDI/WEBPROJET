package com.example.philo.philosophe;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PhilosopheTest {

    /** Le faux superviseur répond à chaque DEMANDE ; le philosophe doit ignorer les accords qui ne sont pas pour lui. */
    @Test
    void demandeMangeLibereEtTermine() throws Exception {
        List<String> types = new ArrayList<>();
        Philosophe[] philo = new Philosophe[1];
        philo[0] = new Philosophe(m -> {
            types.add(m.type());
            if (m.type().equals("DEMANDE")) {
                philo[0].recevoir(new Message(4, "ACCORD", m.demandeId()));       // pas pour lui
                philo[0].recevoir(new Message(3, "ACCORD", "ancienne-demande"));  // pas cette demande
                philo[0].recevoir(new Message(3, "ACCORD", m.demandeId()));
            }
        }, () -> { }, 3, 2);
        philo[0].vivre(2);
        assertThat(types).containsExactly("DEMANDE", "LIBERATION", "DEMANDE", "LIBERATION", "FIN");
    }
}
