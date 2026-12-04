package com.example.philo.superviseur;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class SuperviseurApplication {

    public static final String DEMANDES = "philo-demandes";
    public static final String ACCORDS = "philo-accords";

    public static void main(String[] args) {
        SpringApplication.run(SuperviseurApplication.class, args);
    }

    @Bean
    NewTopic demandes() {
        return TopicBuilder.name(DEMANDES).partitions(5).replicas(1).build();
    }

    @Bean
    NewTopic accords() {
        return TopicBuilder.name(ACCORDS).partitions(1).replicas(1).build();
    }
}
