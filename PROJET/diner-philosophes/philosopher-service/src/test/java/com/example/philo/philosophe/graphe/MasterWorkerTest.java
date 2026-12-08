package com.example.philo.philosophe.graphe;

import com.example.philo.philosophe.PhilosopheApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Partie 5 : un Master (P0) et trois Workers, chacun dans son propre contexte Spring Boot.
 * P1 répond normalement, P2 répond trop tard (3 s pour un délai d'attente de 1 s), P3 est absent (rien n'écoute).
 */
class MasterWorkerTest {

    static final List<ConfigurableApplicationContext> contextes = new ArrayList<>();
    static int[] ports;
    static Master master;

    @BeforeAll
    static void demarrer() throws IOException {
        ports = new int[4];
        for (int i = 0; i < ports.length; i++) {
            try (ServerSocket s = new ServerSocket(0)) {
                ports[i] = s.getLocalPort();
            }
        }
        contextes.add(lancer(0, "--philo.graphe.timeout-ms=1000"));
        contextes.add(lancer(1));
        contextes.add(lancer(2, "--philo.graphe.latence-ms=3000"));
        master = contextes.get(0).getBean(Master.class);
    }

    static ConfigurableApplicationContext lancer(int id, String... autres) {
        String adresses = IntStream.of(ports).mapToObj(p -> "http://localhost:" + p).collect(Collectors.joining(","));
        List<String> args = new ArrayList<>(List.of(
                "--server.port=" + ports[id],
                "--philo.id=" + id,
                "--philo.nombre=4",
                "--philo.adresses=" + adresses,
                "--philo.demarrage-auto=false",
                "--spring.kafka.admin.auto-create=false"));      // pas de Kafka dans ce test
        args.addAll(List.of(autres));
        return new SpringApplicationBuilder(PhilosopheApplication.class).run(args.toArray(String[]::new));
    }

    @AfterAll
    static void arreter() {
        contextes.forEach(ConfigurableApplicationContext::close);
    }

    /** Le Master répartit, le Worker calcule, le Master rassemble : même résultat que la version séquentielle. */
    @Test
    void degresAvecUnWorker() {
        Map<String, Object> r = RestClient.create().post()
                .uri("http://localhost:" + ports[0] + "/master/degres?noeuds=2000&arcs=10000&workers=1")
                .retrieve().body(new ParameterizedTypeReference<>() { });
        assertThat(r).containsEntry("correct", true).containsEntry("workers", 1).containsEntry("relances", 0);
    }

    /** Pannes : les tâches du Worker lent et du Worker absent sont relancées ailleurs ; le résultat reste exact. */
    @Test
    void degresAvecUnWorkerLentEtUnWorkerAbsent() {
        Map<String, Object> r = master.degres(Graphe.aleatoire(2000, 10000, 1), 3);
        assertThat(r).containsEntry("correct", true).containsEntry("workers", 3);
        assertThat((Integer) r.get("relances")).isGreaterThanOrEqualTo(2);
    }

    @Test
    void accessibiliteMalgreLesPannes() {
        Graphe g = new Graphe(6, new int[][] {{0, 1}, {1, 2}, {2, 5}, {3, 4}});
        assertThat(master.accessibilite(g, 3, 0, 5))
                .containsEntry("accessible", true).containsEntry("niveaux", 3).containsEntry("correct", true);
        assertThat(master.accessibilite(g, 3, 0, 4))
                .containsEntry("accessible", false).containsEntry("correct", true);
    }

    @Test
    void accessibiliteSurUnGrapheAleatoire() {
        Graphe g = Graphe.aleatoire(5000, 7000, 3);
        assertThat(master.accessibilite(g, 1, 0, 4999)).containsEntry("correct", true);
    }
}
