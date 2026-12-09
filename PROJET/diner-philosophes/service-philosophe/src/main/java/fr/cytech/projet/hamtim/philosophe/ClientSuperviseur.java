package fr.cytech.projet.hamtim.philosophe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Appels REST vers service-superviseur (parties 2, 3.1 et 3.2). */
@Component
public class ClientSuperviseur {

    private final RestClient http;
    private final String url;

    public ClientSuperviseur(RestClient http, @Value("${philo.superviseur}") String url) {
        this.http = http;
        this.url = url;
    }

    // partie 2 : une fourchette à la fois

    public boolean disponible(int f) {
        return Boolean.TRUE.equals(http.get().uri(url + "/naif/fourchettes/{f}", f).retrieve().body(Boolean.class));
    }

    public void prendre(int f, int philosophe) {
        http.post().uri(url + "/naif/fourchettes/{f}/prendre?philosophe={p}", f, philosophe).retrieve().toBodilessEntity();
    }

    public void liberer(int f, int philosophe) {
        http.post().uri(url + "/naif/fourchettes/{f}/liberer?philosophe={p}", f, philosophe).retrieve().toBodilessEntity();
    }

    // parties 3.1 et 3.2 : les deux fourchettes en une seule demande

    public boolean demanderPaire(int philosophe) {
        Map<?, ?> reponse = http.post().uri(url + "/paire/demande?philosophe={p}", philosophe).retrieve().body(Map.class);
        return reponse != null && Boolean.TRUE.equals(reponse.get("accorde"));
    }

    public void libererPaire(int philosophe) {
        http.post().uri(url + "/paire/liberation?philosophe={p}", philosophe).retrieve().toBodilessEntity();
    }
}
