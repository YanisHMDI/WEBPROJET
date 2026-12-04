package com.example.serviceb;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sans Eureka (eureka.client.enabled=false), Spring Cloud utilise le SimpleDiscoveryClient,
 * un annuaire écrit dans la configuration. Ici servicea pointe vers ce même serveur de test
 * (l'annuaire ne garde que hôte et port) qui répond sur /helloWorld grâce à un contrôleur de test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {
        "server.port=18082",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.client.simple.instances.servicea[0].uri=http://localhost:18082"})
class ServiceBRestControllerTest {

    @Autowired
    TestRestTemplate http;

    @org.springframework.boot.test.context.TestConfiguration
    @org.springframework.web.bind.annotation.RestController
    static class FauxServiceA {
        @org.springframework.web.bind.annotation.GetMapping("/helloWorld")
        String hello() {
            return "Hello world from Service A (port test)!";
        }
    }

    @Test
    void serviceBTrouveServiceADansLAnnuaire() {
        ResponseEntity<String> reponse = http.getForEntity("/helloEureka", String.class);
        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody()).isEqualTo("Hello world from Service A (port test)!");
    }

    @Test
    void annuaire() {
        assertThat(http.getForObject("/annuaire", String.class)).contains("servicea");
    }
}
