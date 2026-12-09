package fr.cytech.projet.hamtim.philosophe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Publie les événements du philosophe dans Kafka, où le moniteur les lit (communication asynchrone, partie 6). */
@Component
public class EnvoiAuMoniteur {

    private static final Logger log = LoggerFactory.getLogger(EnvoiAuMoniteur.class);

    private final KafkaTemplate<String, Evenement> kafka;

    public EnvoiAuMoniteur(KafkaTemplate<String, Evenement> kafka) {
        this.kafka = kafka;
    }

    /**
     * Envoi synchrone : on attend l'accusé de réception de Kafka. Ainsi le DONE d'un philosophe est enregistré
     * avant qu'il rende ses fourchettes, et le moniteur ne peut pas recevoir le repas suivant avant la fin du
     * précédent. Si Kafka est en panne, l'événement est perdu mais le philosophe continue de vivre.
     */
    public void publier(Evenement e) {
        try {
            kafka.send(ApplicationPhilosophe.TOPIC, String.valueOf(e.philosophe()), e).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.warn("Événement non transmis au moniteur ({}) : {}", ex.getClass().getSimpleName(), e);
        }
    }
}
