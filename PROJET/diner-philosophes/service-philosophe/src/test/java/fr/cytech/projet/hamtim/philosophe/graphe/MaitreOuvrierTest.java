package fr.cytech.projet.hamtim.philosophe.graphe;

import fr.cytech.projet.hamtim.philosophe.ApplicationPhilosophe;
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
 * Partie 5 : un maître (P0) et trois ouvriers, chacun dans son propre contexte Spring Boot.
 * P1 répond normalement, P2 répond trop tard (3 s pour un délai d'attente de 1 s), P3 est absent (rien n'écoute).
 */
class MaitreOuvrierTest {

    static final List<ConfigurableApplicationContext> contextes = new ArrayList<>();
    static int[] ports;
    static Maitre maitre;

    @BeforeAll
    static void demarrer() throws IOException {
        ports = new int[4];
        for (int i = 0; i < ports.length; i++) {
            try (ServerSocket s = new ServerSocket(0)) {
                ports[i] = s.getLocalPort();
            }
        }
        contextes.add(lancer(0, "--philo.graphe.attente-max-ms=1000"));
        contextes.add(lancer(1));
        contextes.add(lancer(2, "--philo.graphe.latence-ms=3000"));
        maitre = contextes.get(0).getBean(Maitre.class);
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
        return new SpringApplicationBuilder(ApplicationPhilosophe.class).run(args.toArray(String[]::new));
    }

    @AfterAll
    static void arreter() {
        contextes.forEach(ConfigurableApplicationContext::close);
    }

    /** Le maître répartit, l'ouvrier calcule, le maître rassemble : même résultat que la version séquentielle. */
    @Test
    void degresAvecUnOuvrier() {
        Map<String, Object> r = RestClient.create().post()
                .uri("http://localhost:" + ports[0] + "/maitre/degres?noeuds=2000&arcs=10000&ouvriers=1")
                .retrieve().body(new ParameterizedTypeReference<>() { });
        assertThat(r).containsEntry("correct", true).containsEntry("ouvriers", 1).containsEntry("relances", 0);
    }

    /** Pannes : les tâches de l'ouvrier lent et de l'ouvrier absent sont relancées ailleurs ; le résultat reste exact. */
    @Test
    void degresAvecUnOuvrierLentEtUnOuvrierAbsent() {
        Map<String, Object> r = maitre.degres(Graphe.aleatoire(2000, 10000, 1), 3);
        assertThat(r).containsEntry("correct", true).containsEntry("ouvriers", 3);
        assertThat((Integer) r.get("relances")).isGreaterThanOrEqualTo(2);
    }

    @Test
    void accessibiliteMalgreLesPannes() {
        Graphe g = new Graphe(6, new int[][] {{0, 1}, {1, 2}, {2, 5}, {3, 4}});
        assertThat(maitre.accessibilite(g, 3, 0, 5))
                .containsEntry("accessible", true).containsEntry("niveaux", 3).containsEntry("correct", true);
        assertThat(maitre.accessibilite(g, 3, 0, 4))
                .containsEntry("accessible", false).containsEntry("correct", true);
    }

    @Test
    void accessibiliteSurUnGrapheAleatoire() {
        Graphe g = Graphe.aleatoire(5000, 7000, 3);
        assertThat(maitre.accessibilite(g, 1, 0, 4999)).containsEntry("correct", true);
    }
}
