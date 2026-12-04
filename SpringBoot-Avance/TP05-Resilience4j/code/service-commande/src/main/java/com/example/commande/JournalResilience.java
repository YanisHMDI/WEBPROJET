package com.example.commande;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Affiche dans les logs les tentatives du Retry et les changements d'état du Circuit Breaker. */
@Component
public class JournalResilience implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(JournalResilience.class);

    private final CircuitBreakerRegistry circuitBreakers;
    private final RetryRegistry retries;

    public JournalResilience(CircuitBreakerRegistry circuitBreakers, RetryRegistry retries) {
        this.circuitBreakers = circuitBreakers;
        this.retries = retries;
    }

    @Override
    public void run(ApplicationArguments args) {
        circuitBreakers.circuitBreaker("clientService").getEventPublisher()
                .onStateTransition(e -> log.warn("CIRCUIT BREAKER : {}", e.getStateTransition()))
                .onCallNotPermitted(e -> log.info("Circuit OUVERT : appel refusé sans contacter service-client"));
        retries.retry("clientService").getEventPublisher()
                .onRetry(e -> log.info("RETRY : tentative {} échouée ({}), nouvel essai dans {}",
                        e.getNumberOfRetryAttempts(), e.getLastThrowable().getClass().getSimpleName(), e.getWaitInterval()));
    }
}
