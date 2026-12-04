package com.example.commandes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/commandes")
public class CommandeController {

    private static final Logger log = LoggerFactory.getLogger(CommandeController.class);

    private final KafkaTemplate<String, CommandeCreee> kafka;
    private final AtomicLong prochainId = new AtomicLong(System.currentTimeMillis() % 100_000);

    public CommandeController(KafkaTemplate<String, CommandeCreee> kafka) {
        this.kafka = kafka;
    }

    /**
     * Reçoit une commande en JSON et publie l'événement dans le topic.
     * Le service ne connaît pas ses consommateurs : il ne fait aucun appel REST vers eux.
     */
    @PostMapping
    public ResponseEntity<?> creer(@RequestBody CommandeCreee demande) throws Exception {
        if (demande.clientId() == null || demande.produit() == null || demande.montant() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("erreur", "client_id, produit et montant > 0 sont obligatoires"));
        }
        CommandeCreee commande = new CommandeCreee(
                demande.commandeId() != null ? demande.commandeId() : prochainId.incrementAndGet(),
                demande.clientId(), demande.produit(), demande.montant(),
                demande.date() != null ? demande.date() : LocalDate.now());

        // clé = id du client : toutes les commandes d'un client vont dans la même partition, donc restent dans l'ordre
        SendResult<String, CommandeCreee> envoi = kafka
                .send(CommandesServiceApplication.TOPIC, String.valueOf(commande.clientId()), commande)
                .get(10, TimeUnit.SECONDS);
        log.info("Commande {} publiée dans {} (partition {}, offset {})", commande.commandeId(),
                CommandesServiceApplication.TOPIC, envoi.getRecordMetadata().partition(), envoi.getRecordMetadata().offset());
        return ResponseEntity.status(HttpStatus.CREATED).body(commande);
    }
}
