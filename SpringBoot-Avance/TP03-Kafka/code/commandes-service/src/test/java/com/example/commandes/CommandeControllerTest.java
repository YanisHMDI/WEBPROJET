package com.example.commandes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Un broker Kafka est lancé en mémoire pour le test (EmbeddedKafka). */
@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 3, topics = CommandesServiceApplication.TOPIC)
class CommandeControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    EmbeddedKafkaBroker broker;

    @Test
    void laCommandeEstPublieeEnJson() throws Exception {
        mvc.perform(post("/commandes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commande_id\":10,\"client_id\":2,\"produit\":\"PC\",\"montant\":1200,\"date\":\"2026-11-15\"}"))
                .andExpect(status().isCreated());

        Map<String, Object> config = KafkaTestUtils.consumerProps("test", "true", broker);
        config.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(config,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, CommandesServiceApplication.TOPIC);
            ConsumerRecord<String, String> message = KafkaTestUtils.getSingleRecord(consumer, CommandesServiceApplication.TOPIC);
            assertThat(message.key()).isEqualTo("2");
            JsonNode json = new ObjectMapper().readTree(message.value());
            assertThat(json.get("commande_id").asLong()).isEqualTo(10);
            assertThat(json.get("client_id").asLong()).isEqualTo(2);
            assertThat(json.get("produit").asText()).isEqualTo("PC");
            assertThat(json.get("montant").asDouble()).isEqualTo(1200.0);
            assertThat(json.get("date").asText()).isEqualTo("2026-11-15");
        }
    }

    @Test
    void commandeIncompleteRefusee() throws Exception {
        mvc.perform(post("/commandes").contentType(MediaType.APPLICATION_JSON).content("{\"produit\":\"PC\"}"))
                .andExpect(status().isBadRequest());
    }
}
