package com.example.clients;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Nombre total de commandes de chaque client (en mémoire). */
@Component
public class CommandesParClient {

    private final Map<Long, AtomicLong> compteurs = new ConcurrentHashMap<>();

    public long ajouter(long clientId) {
        return compteurs.computeIfAbsent(clientId, id -> new AtomicLong()).incrementAndGet();
    }

    public Map<Long, Long> tous() {
        Map<Long, Long> copie = new TreeMap<>();
        compteurs.forEach((id, n) -> copie.put(id, n.get()));
        return copie;
    }
}
