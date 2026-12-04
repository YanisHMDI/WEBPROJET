package com.example.philo.philosophe;

import org.springframework.web.client.RestClient;

import java.util.Map;

/** Appels REST vers le superviseur. */
public class SuperviseurRest implements Superviseur {

    private final RestClient http;

    public SuperviseurRest(RestClient http) {
        this.http = http;
    }

    @Override
    public boolean demander(int philosophe) {
        Map<?, ?> reponse = http.post().uri("/api/fourchettes/demande?philosophe={p}", philosophe)
                .retrieve().body(Map.class);
        return reponse != null && Boolean.TRUE.equals(reponse.get("accorde"));
    }

    @Override
    public void liberer(int philosophe) {
        http.post().uri("/api/fourchettes/liberation?philosophe={p}", philosophe).retrieve().toBodilessEntity();
    }

    @Override
    public void fin(int philosophe) {
        http.post().uri("/api/fin?philosophe={p}", philosophe).retrieve().toBodilessEntity();
    }
}
