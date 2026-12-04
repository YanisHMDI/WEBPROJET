package com.example.philo.distribue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "philo.demarrage-auto", havingValue = "true", matchIfMissing = true)
public class Demarrage implements ApplicationRunner {

    private final ApplicationContext contexte;
    private final PhilosopheDistribue philosophe;
    private final KafkaListenerEndpointRegistry listeners;
    private final int repas;

    public Demarrage(ApplicationContext contexte, PhilosopheDistribue philosophe,
                     KafkaListenerEndpointRegistry listeners, @Value("${philo.repas:3}") int repas) {
        this.contexte = contexte;
        this.philosophe = philosophe;
        this.listeners = listeners;
        this.repas = repas;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (listeners.getListenerContainers().stream().anyMatch(c -> c.getAssignedPartitions() == null
                || c.getAssignedPartitions().isEmpty()) && System.nanoTime() < limite) {
            Thread.sleep(100);
        }
        philosophe.vivre(repas);
        System.exit(SpringApplication.exit(contexte, () -> 0));
    }
}
