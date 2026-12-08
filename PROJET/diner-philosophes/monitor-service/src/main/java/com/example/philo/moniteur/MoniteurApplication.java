package com.example.philo.moniteur;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class MoniteurApplication {

    /** Topic des événements des philosophes. Une seule partition : le moniteur les lit dans l'ordre d'écriture. */
    public static final String TOPIC = "philo-evenements";

    public static void main(String[] args) {
        SpringApplication.run(MoniteurApplication.class, args);
    }

    @Bean
    NewTopic evenements() {
        return TopicBuilder.name(TOPIC).partitions(1).replicas(1).build();
    }
}
