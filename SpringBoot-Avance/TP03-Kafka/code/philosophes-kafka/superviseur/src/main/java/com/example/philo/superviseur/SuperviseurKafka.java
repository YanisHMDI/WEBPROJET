package com.example.philo.superviseur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Lit les demandes dans "philo-demandes" et répond dans "philo-accords".
 * Différence avec la version REST : le philosophe ne réessaie pas en boucle. Une demande qui ne peut
 * pas être servie reste en attente ici et l'accord part dès qu'un voisin libère ses fourchettes.
 */
@Component
public class SuperviseurKafka {

    private static final Logger log = LoggerFactory.getLogger(SuperviseurKafka.class);

    /** Envoi d'un accord (clé, message) : KafkaTemplate en vrai, une liste dans les tests. */
    private final BiConsumer<String, Message> envoi;
    private final Table table;
    private final Map<Integer, String> demandesEnCours = new HashMap<>();

    @Autowired // deux constructeurs : on indique à Spring lequel utiliser
    public SuperviseurKafka(KafkaTemplate<String, Message> kafka, @Value("${philo.nombre:5}") int nombre) {
        this((cle, message) -> kafka.send(SuperviseurApplication.ACCORDS, cle, message), nombre);
    }

    SuperviseurKafka(BiConsumer<String, Message> envoi, int nombre) {
        this.envoi = envoi;
        this.table = new Table(nombre);
    }

    /** Un seul consommateur (concurrency = 1) : les messages sont traités un par un, dans l'ordre de chaque partition. */
    @KafkaListener(topics = SuperviseurApplication.DEMANDES, concurrency = "1")
    public void recevoir(Message m) {
        switch (m.type()) {
            case "DEMANDE" -> {
                demandesEnCours.put(m.philosophe(), m.demandeId());
                if (table.demander(m.philosophe())) {
                    accorder(m.philosophe());
                }
            }
            case "LIBERATION" -> {
                table.liberer(m.philosophe());
                // les fourchettes libérées peuvent servir des philosophes en attente, le plus ancien d'abord
                for (int p : table.enAttente()) {
                    if (table.demander(p)) {
                        accorder(p);
                    }
                }
            }
            case "FIN" -> {
                log.info("P{} a terminé et quitte la table", m.philosophe());
                if (table.terminer(m.philosophe())) {
                    log.info("Tous les philosophes ont terminé. Ordre dans lequel ils ont été servis : {}",
                            table.ordreServi().stream().map(p -> "P" + p).toList());
                }
            }
            default -> log.warn("Message ignoré : {}", m);
        }
    }

    private void accorder(int p) {
        log.info("P{} servi : fourchettes F{} et F{}", p, table.gauche(p), table.droite(p));
        envoi.accept(String.valueOf(p), new Message(p, "ACCORD", demandesEnCours.remove(p)));
    }

    Table table() {
        return table;
    }
}
