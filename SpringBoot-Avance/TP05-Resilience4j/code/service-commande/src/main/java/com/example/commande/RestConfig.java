package com.example.commande;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestConfig {

    /** Comme dans le sujet : RestTemplate sans délai d'attente (il peut attendre indéfiniment). */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
