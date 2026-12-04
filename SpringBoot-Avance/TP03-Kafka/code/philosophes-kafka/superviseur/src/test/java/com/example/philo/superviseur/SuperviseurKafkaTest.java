package com.example.philo.superviseur;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SuperviseurKafkaTest {

    @Test
    void uneDemandeEnAttenteEstServieALaLiberation() {
        List<Message> envoyes = new ArrayList<>();
        SuperviseurKafka superviseur = new SuperviseurKafka((cle, m) -> envoyes.add(m), 5);

        superviseur.recevoir(new Message(0, "DEMANDE", "a"));    // servi
        superviseur.recevoir(new Message(1, "DEMANDE", "b"));    // F1 occupée : en attente
        assertThat(envoyes).containsExactly(new Message(0, "ACCORD", "a"));

        superviseur.recevoir(new Message(0, "LIBERATION", null));
        assertThat(envoyes).containsExactly(new Message(0, "ACCORD", "a"), new Message(1, "ACCORD", "b"));
        assertThat(superviseur.table().ordreServi()).containsExactly(0, 1);
    }

    @Test
    void finQuandTousOntTermine() {
        SuperviseurKafka superviseur = new SuperviseurKafka((cle, m) -> { }, 2);
        superviseur.recevoir(new Message(0, "FIN", null));
        superviseur.recevoir(new Message(1, "FIN", null));
        assertThat(superviseur.table().etat().get("termines")).isEqualTo(List.of(0, 1));
    }
}
