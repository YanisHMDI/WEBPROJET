package fr.cytech.projet.hamtim.moniteur;

import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Test d'intégration : un événement publié dans Kafka (broker embarqué) apparaît sur le tableau de bord. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(topics = ApplicationMoniteur.TOPIC, partitions = 1)
class MoniteurIntegrationTest {

    @Autowired
    TestRestTemplate http;
    @Autowired
    EmbeddedKafkaBroker kafka;
    @Autowired
    Moniteur moniteur;

    @Test
    void unEvenementPublieDansKafkaArriveSurLeTableauDeBord() throws Exception {
        try (Producer<String, Evenement> producteur = new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(kafka), new StringSerializer(), new JsonSerializer<Evenement>()).createProducer()) {
            producteur.send(new ProducerRecord<>(ApplicationMoniteur.TOPIC, "3",
                    new Evenement(3, "EATING", 7, List.of(3, 4), "JETONS"))).get();
        }
        long limite = System.currentTimeMillis() + 20_000;
        while (moniteur.recus() == 0 && System.currentTimeMillis() < limite) {
            Thread.sleep(100);
        }

        assertThat(moniteur.recus()).isEqualTo(1);
        assertThat(http.getForObject("/", String.class))
                .contains("Partie 3.3").contains("P3").contains("mange").contains("F3 F4");
        assertThat(http.getForObject("/api/etat", String.class)).contains("\"evenementsRecus\":1");
    }
}
