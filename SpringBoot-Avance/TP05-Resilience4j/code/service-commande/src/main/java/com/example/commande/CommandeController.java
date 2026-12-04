package com.example.commande;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/commandes")
public class CommandeController {

    private static final Logger log = LoggerFactory.getLogger(CommandeController.class);

    private final RestTemplate restTemplate;
    private final String urlClient;
    /** Nombre d'appels réellement envoyés à service-client (pour observer Retry et Circuit Breaker). */
    private final AtomicInteger appels = new AtomicInteger();

    public CommandeController(RestTemplate restTemplate, @Value("${service-client.url}") String urlClient) {
        this.restTemplate = restTemplate;
        this.urlClient = urlClient;
    }

    /** Sections 5 à 7 : Retry + Circuit Breaker + fallback, appel synchrone. */
    @Retry(name = "clientService")
    @CircuitBreaker(name = "clientService", fallbackMethod = "clientFallback")
    @GetMapping("/{id}")
    public String getCommande(@PathVariable Long id) {
        Client client = appelerServiceClient();
        return "Commande " + id + " pour le client " + client.nom();
    }

    /**
     * Sections 9 et 10 : TimeLimiter. Il ne sait limiter que des appels asynchrones,
     * d'où le CompletableFuture : l'appel part dans un autre thread, et on cesse de l'attendre après 2 s.
     */
    @Retry(name = "clientService")
    @CircuitBreaker(name = "clientService", fallbackMethod = "clientFallbackAsync")
    @TimeLimiter(name = "clientService")
    @GetMapping("/async/{id}")
    public CompletableFuture<String> getCommandeAsync(@PathVariable Long id) {
        return CompletableFuture.supplyAsync(() -> "Commande " + id + " pour le client " + appelerServiceClient().nom());
    }

    @GetMapping("/appels")
    public int appels() {
        return appels.get();
    }

    private Client appelerServiceClient() {
        log.info("→ appel n°{} de service-client", appels.incrementAndGet());
        return restTemplate.getForObject(urlClient + "/clients/1", Client.class);
    }

    /** Même paramètres que la méthode protégée + l'exception. */
    public String clientFallback(Long id, Throwable exception) {
        log.warn("Fallback pour la commande {} : {}", id, exception.toString());
        return "Service Client indisponible. Commande " + id + " traitée en mode dégradé.";
    }

    public CompletableFuture<String> clientFallbackAsync(Long id, Throwable exception) {
        return CompletableFuture.completedFuture(clientFallback(id, exception));
    }
}
