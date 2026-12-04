package com.example.clients;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CommandesListener {

    private static final Logger log = LoggerFactory.getLogger(CommandesListener.class);

    private final CommandesParClient compteurs;

    public CommandesListener(CommandesParClient compteurs) {
        this.compteurs = compteurs;
    }

    /** Appelée pour chaque message du topic ; le group-id vient de application.yml. */
    @KafkaListener(topics = "commandes-creees")
    public void recevoir(ConsumerRecord<String, CommandeCreee> message) {
        CommandeCreee c = message.value();
        long total = compteurs.ajouter(c.clientId());
        log.info("[partition {} offset {}] Commande {} : client {}, produit {}, montant {} € — total pour le client {} : {} commande(s)",
                message.partition(), message.offset(), c.commandeId(), c.clientId(), c.produit(), c.montant(),
                c.clientId(), total);
    }
}
