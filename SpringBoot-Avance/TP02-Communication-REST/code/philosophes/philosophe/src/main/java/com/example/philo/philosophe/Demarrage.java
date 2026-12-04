package com.example.philo.philosophe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Lance la boucle au démarrage puis arrête le micro-service quand le philosophe a fini. */
@Component
@ConditionalOnProperty(name = "philo.demarrage-auto", havingValue = "true", matchIfMissing = true)
public class Demarrage implements ApplicationRunner {

    private final ApplicationContext contexte;
    private final Philosophe philosophe;

    public Demarrage(ApplicationContext contexte, RestClient.Builder builder,
                     @Value("${philo.id}") int id, @Value("${philo.repas:3}") int repas,
                     @Value("${philo.duree-max-ms:1000}") long dureeMaxMs,
                     @Value("${philo.superviseur-url:http://localhost:8090}") String url) {
        this.contexte = contexte;
        this.philosophe = new Philosophe(id, repas, dureeMaxMs, new SuperviseurRest(builder.baseUrl(url).build()));
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        philosophe.vivre();
        System.exit(SpringApplication.exit(contexte, () -> 0));
    }
}
