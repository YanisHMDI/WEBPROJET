package com.example.philo.philosophe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Un philosophe qui demande ses fourchettes par Kafka.
 * Les accords de tous les philosophes passent dans le même topic : chacun garde seulement
 * celui qui porte l'identifiant de SA demande.
 */
@Component
public class Philosophe {

    private static final Logger log = LoggerFactory.getLogger(Philosophe.class);

    /** Envoi d'un message au superviseur : KafkaTemplate en vrai, une liste dans les tests. */
    private final Consumer<Message> envoi;
    private final Runnable vider;
    private final int id;
    private final long dureeMaxMs;
    private final BlockingQueue<String> accords = new LinkedBlockingQueue<>();

    @Autowired // deux constructeurs : on indique à Spring lequel utiliser
    public Philosophe(KafkaTemplate<String, Message> kafka, @Value("${philo.id}") int id,
                      @Value("${philo.duree-max-ms:1000}") long dureeMaxMs) {
        // clé = id du philosophe : ses messages restent dans l'ordre (même partition)
        this(m -> kafka.send("philo-demandes", String.valueOf(m.philosophe()), m), kafka::flush, id, dureeMaxMs);
    }

    Philosophe(Consumer<Message> envoi, Runnable vider, int id, long dureeMaxMs) {
        this.envoi = envoi;
        this.vider = vider;
        this.id = id;
        this.dureeMaxMs = dureeMaxMs;
    }

    /** Un groupe par philosophe : chacun reçoit tous les accords et filtre les siens. */
    @KafkaListener(topics = "philo-accords", groupId = "philosophe-${philo.id}-${random.uuid}")
    public void recevoir(Message accord) {
        if (accord.philosophe() == id && "ACCORD".equals(accord.type())) {
            accords.add(accord.demandeId());
        }
    }

    public void vivre(int repas) throws InterruptedException {
        for (int r = 1; r <= repas; r++) {
            log.info("P{} réfléchit", id);
            pause();
            String demande = UUID.randomUUID().toString();
            log.info("P{} attend ses fourchettes", id);
            envoyer("DEMANDE", demande);
            attendreAccord(demande);
            log.info("P{} mange (repas {}/{})", id, r, repas);
            pause();
            envoyer("LIBERATION", null);
        }
        envoyer("FIN", null);
        vider.run(); // s'assurer que FIN est bien parti avant d'arrêter le micro-service
        log.info("P{} fin : il a mangé {} fois et quitte la table", id, repas);
    }

    private void attendreAccord(String demande) throws InterruptedException {
        while (true) {
            String recu = accords.poll(30, TimeUnit.SECONDS);
            if (demande.equals(recu)) {
                return;
            }
            if (recu == null) {
                log.warn("P{} attend toujours son accord (superviseur arrêté ?)", id);
            }
        }
    }

    private void envoyer(String type, String demandeId) {
        envoi.accept(new Message(id, type, demandeId));
    }

    private void pause() throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextLong(dureeMaxMs / 2, dureeMaxMs + 1));
    }
}
