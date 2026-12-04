package com.example.clients;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CommandesParClientTest {

    @Test
    void compteLesCommandesDeChaqueClient() {
        CommandesParClient compteurs = new CommandesParClient();
        compteurs.ajouter(2);
        compteurs.ajouter(1);
        assertThat(compteurs.ajouter(2)).isEqualTo(2);
        assertThat(compteurs.tous()).isEqualTo(Map.of(1L, 1L, 2L, 2L));
    }
}
