package com.example.philo.distribue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Branche l'algorithme sur Kafka : un topic commun, chacun ne traite que les messages qui lui sont adressés. */
@Component
public class PhilosopheDistribue {

    private static final Logger log = LoggerFactory.getLogger(PhilosopheDistribue.class);

    private final KafkaTemplate<String, Message> kafka;
    private final ChandyMisra algo;
    private final int id;
    private final int n;
    private final String partie;
    private final long dureeMaxMs;
    private final Set<Integer> termines = ConcurrentHashMap.newKeySet();

    public PhilosopheDistribue(KafkaTemplate<String, Message> kafka, @Value("${philo.id}") int id,
                               @Value("${philo.nombre:5}") int n, @Value("${philo.partie}") String partie,
                               @Value("${philo.duree-max-ms:1000}") long dureeMaxMs) {
        this.kafka = kafka;
        this.id = id;
        this.n = n;
        this.partie = partie;
        this.dureeMaxMs = dureeMaxMs;
        this.algo = new ChandyMisra(id, n, partie, m -> kafka.send(DistribueApplication.TOPIC, String.valueOf(m.a()), m));
    }

    /** Groupe propre à chaque philosophe : tous reçoivent tous les messages. */
    @KafkaListener(topics = DistribueApplication.TOPIC, groupId = "distribue-${philo.id}-${random.uuid}")
    public void recevoir(Message m) {
        if (!partie.equals(m.partie())) {
            return;
        }
        if ("FIN".equals(m.type())) {
            termines.add(m.de());
            synchronized (termines) {
                termines.notifyAll();
            }
        } else {
            algo.recevoir(m);
        }
    }

    public void vivre(int repas) throws InterruptedException {
        for (int r = 1; r <= repas; r++) {
            log.info("P{} réfléchit", id);
            pause();
            log.info("P{} a faim et demande ses fourchettes à ses voisins", id);
            algo.avoirFaim();
            log.info("P{} mange avec F{} et F{} (repas {}/{})", id, algo.gauche(), algo.droite(), r, repas);
            pause();
            algo.finirRepas();
        }
        log.info("P{} a fini ses {} repas ({} messages envoyés) ; il reste pour prêter ses fourchettes", id, repas,
                algo.messagesEnvoyes());
        for (int a = 0; a < n; a++) {
            kafka.send(DistribueApplication.TOPIC, String.valueOf(a), new Message(partie, id, a, "FIN", -1));
        }
        // on ne quitte que lorsque tout le monde a fini : un voisin peut encore avoir besoin de nos fourchettes
        synchronized (termines) {
            while (termines.size() < n) {
                termines.wait(1000);
            }
        }
        log.info("P{} fin : tous les philosophes ont terminé", id);
    }

    private void pause() throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextLong(dureeMaxMs / 2, dureeMaxMs + 1));
    }
}
