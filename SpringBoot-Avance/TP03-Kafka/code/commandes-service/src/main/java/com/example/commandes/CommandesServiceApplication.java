package com.example.commandes;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class CommandesServiceApplication {

    public static final String TOPIC = "commandes-creees";

    public static void main(String[] args) {
        SpringApplication.run(CommandesServiceApplication.class, args);
    }

    /** Crée le topic au démarrage s'il n'existe pas : 3 partitions pour pouvoir répartir entre consommateurs. */
    @Bean
    NewTopic commandesCreees() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }
}
