package com.example.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class ClientServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClientServiceApplication.class, args);
    }

    /** Client HTTP vers produit-service ; l'adresse vient de la configuration (pas codée en dur). */
    @Bean
    RestClient produitClient(RestClient.Builder builder, @Value("${produit-service.url}") String url) {
        return builder.baseUrl(url).build();
    }
}
