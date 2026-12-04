package com.example.philo.distribue;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class DistribueApplication {

    public static final String TOPIC = "philo-voisins";

    public static void main(String[] args) {
        SpringApplication.run(DistribueApplication.class, args);
    }

    @Bean
    NewTopic voisins() {
        return TopicBuilder.name(TOPIC).partitions(1).replicas(1).build();
    }
}
