package com.example.philo.distribue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;

/** Vérifie que le contexte Spring démarre (injection, configuration Kafka). */
@SpringBootTest(properties = {"spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}", "philo.demarrage-auto=false"})
@EmbeddedKafka(topics = "philo-voisins")
class DemarrageTest {

    @Test
    void leContexteDemarre() {
    }
}
