package com.example.commande;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * service-client est remplacé par un faux contrôleur dans le même serveur de test (port 18080),
 * qu'on peut mettre « en panne » ou rendre lent. Délais raccourcis pour que les tests soient rapides.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {
        "server.port=18080",
        "service-client.url=http://localhost:18080/faux",
        "resilience4j.retry.instances.clientService.wait-duration=10ms",
        "resilience4j.timelimiter.instances.clientService.timeout-duration=300ms",
        "resilience4j.circuitbreaker.instances.clientService.wait-duration-in-open-state=500ms"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ResilienceTest {

    static volatile String mode = "ok";   // ok, panne ou lent

    @TestConfiguration
    @RestController
    static class FauxServiceClient {
        @GetMapping("/faux/clients/1")
        Client client() throws InterruptedException {
            if (mode.equals("panne")) {
                throw new IllegalStateException("panne simulée");   // → erreur 500
            }
            if (mode.equals("lent")) {
                Thread.sleep(1000);
            }
            return new Client(1L, "Alice");
        }
    }

    @Autowired
    TestRestTemplate http;
    @Autowired
    CircuitBreakerRegistry registre;

    @BeforeEach
    void reinitialiser() {
        mode = "ok";
    }

    private int appels() {
        return http.getForObject("/commandes/appels", Integer.class);
    }

    @Test
    void fonctionnementNormal() {
        assertThat(http.getForObject("/commandes/10", String.class)).isEqualTo("Commande 10 pour le client Alice");
    }

    @Test
    void panneFallbackApresTroisTentatives() {
        mode = "panne";
        assertThat(http.getForObject("/commandes/10", String.class))
                .isEqualTo("Service Client indisponible. Commande 10 traitée en mode dégradé.");
        assertThat(appels()).isEqualTo(3);   // max-attempts: 3
    }

    @Test
    void leCircuitSOuvrePuisSeReferme() throws Exception {
        CircuitBreaker cb = registre.circuitBreaker("clientService");
        mode = "panne";
        for (int i = 0; i < 5; i++) {
            http.getForObject("/commandes/10", String.class);
        }
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        int avant = appels();
        http.getForObject("/commandes/10", String.class);
        assertThat(appels()).as("circuit ouvert : service-client n'est plus appelé").isEqualTo(avant);

        mode = "ok";
        Thread.sleep(600);                    // wait-duration-in-open-state
        http.getForObject("/commandes/10", String.class);
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
        assertThat(http.getForObject("/commandes/10", String.class)).isEqualTo("Commande 10 pour le client Alice");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void timeLimiterCoupeLesAppelsTropLents() {
        mode = "lent";
        long debut = System.currentTimeMillis();
        assertThat(http.getForObject("/commandes/async/10", String.class)).contains("mode dégradé");
        // 3 tentatives de 300 ms + 2 attentes de 10 ms, bien moins que 3 × 1 s
        assertThat(System.currentTimeMillis() - debut).isLessThan(2500);
    }

    @Test
    void sansTimeLimiterOnAttendLeServiceLent() {
        mode = "lent";
        long debut = System.currentTimeMillis();
        assertThat(http.getForObject("/commandes/10", String.class)).isEqualTo("Commande 10 pour le client Alice");
        assertThat(System.currentTimeMillis() - debut).isGreaterThanOrEqualTo(1000);
    }
}
