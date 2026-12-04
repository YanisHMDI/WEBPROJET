package com.example.clients;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Envoie du JSON brut dans le topic et vérifie que le consommateur le compte. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(partitions = 3, topics = "commandes-creees")
class CommandesListenerTest {

    @Autowired
    EmbeddedKafkaBroker broker;
    @Autowired
    CommandesParClient compteurs;

    @Test
    void consommeLesEvenements() {
        KafkaTemplate<String, String> kafka = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker), new StringSerializer(), new StringSerializer()));
        kafka.send("commandes-creees", "2", "{\"commande_id\":10,\"client_id\":2,\"produit\":\"PC\",\"montant\":1200,\"date\":\"2026-11-15\"}");
        kafka.send("commandes-creees", "2", "{\"commande_id\":11,\"client_id\":2,\"produit\":\"Souris\",\"montant\":20,\"date\":\"2026-11-16\"}");
        kafka.send("commandes-creees", "x", "pas du json");   // écarté sans bloquer la suite
        kafka.send("commandes-creees", "5", "{\"commande_id\":12,\"client_id\":5,\"produit\":\"PC\",\"montant\":900,\"date\":\"2026-12-01\"}");

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(compteurs.tous()).isEqualTo(Map.of(2L, 2L, 5L, 1L)));
    }
}
