package fr.cytech.projet.hamtim.philosophe.jetons;

import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Envoi des messages du protocole en HTTP (POST vers /jetons/... du destinataire).
 * <ul>
 *   <li>en arrière-plan : le protocole n'attend jamais le réseau (il est appelé dans une section synchronisée) ;</li>
 *   <li>retransmis par Resilience4j (Retry « messages », configuré dans application.yml) tant que le destinataire
 *       ne répond pas : un philosophe momentanément injoignable reçoit ses messages à son retour.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "JETONS")
public class EnvoiHttp implements Envoi, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(EnvoiHttp.class);

    private final RestClient http;
    private final List<String> adresses;
    private final Retry retry;
    private final long delaiMaxMs;
    private final ExecutorService envois = Executors.newCachedThreadPool();

    public EnvoiHttp(RestClient http, @Value("${philo.adresses}") List<String> adresses, RetryRegistry retries,
                     @Value("${philo.reseau.delai-max-ms:0}") long delaiMaxMs) {
        this.http = http;
        this.adresses = adresses;
        this.retry = retries.retry("messages");
        this.delaiMaxMs = delaiMaxMs;
        retry.getEventPublisher().onRetry(e -> log.warn("Retransmission n°{} : {}",
                e.getNumberOfRetryAttempts(), e.getLastThrowable().getMessage()));
    }

    @Override
    public void demande(int destinataire, Demande demande) {
        poster(destinataire, "/jetons/demande", demande);
    }

    @Override
    public void jeton(int destinataire, Jeton jeton) {
        poster(destinataire, "/jetons/jeton", jeton);
    }

    @Override
    public void liberation(int destinataire, Liberation liberation) {
        poster(destinataire, "/jetons/liberation", liberation);
    }

    private void poster(int destinataire, String chemin, Object message) {
        String url = adresses.get(destinataire) + chemin;
        envois.submit(() -> {
            try {
                retardSimule();
                Retry.decorateCheckedRunnable(retry, () -> http.post().uri(url)
                        .contentType(MediaType.APPLICATION_JSON).body(message)
                        .retrieve().toBodilessEntity()).run();
            } catch (Throwable e) {
                log.error("Message abandonné pour P{} ({}) : {}", destinataire, e.getMessage(), message);
            }
        });
    }

    /** Injection de pannes (tests de résilience) : retard aléatoire, donc messages reçus dans le désordre. */
    private void retardSimule() throws InterruptedException {
        if (delaiMaxMs > 0) {
            Thread.sleep(ThreadLocalRandom.current().nextLong(delaiMaxMs + 1));
        }
    }

    @Override
    public void destroy() {
        envois.shutdownNow();
    }
}
