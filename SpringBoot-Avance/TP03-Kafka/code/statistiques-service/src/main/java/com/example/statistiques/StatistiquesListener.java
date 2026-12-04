package com.example.statistiques;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class StatistiquesListener {

    private static final Logger log = LoggerFactory.getLogger(StatistiquesListener.class);

    private final Statistiques statistiques;

    public StatistiquesListener(Statistiques statistiques) {
        this.statistiques = statistiques;
    }

    @KafkaListener(topics = "commandes-creees")
    public void recevoir(CommandeCreee c) {
        statistiques.ajouter(c);
        log.info("Commande {} ({} : {} €) — {} commande(s) de {}, CA de {} : {} €", c.commandeId(), c.produit(),
                c.montant(), statistiques.commandesPour(c.produit()), c.produit(), YearMonth.from(c.date()),
                statistiques.chiffreAffaires(YearMonth.from(c.date())));
    }
}
