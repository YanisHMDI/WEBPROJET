package com.example.commandes;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

/**
 * L'événement publié dans Kafka. Exemple :
 * {"commande_id":10,"client_id":2,"produit":"PC","montant":1200.0,"date":"2026-12-04"}
 * La date a été ajoutée à l'événement du sujet pour calculer le chiffre d'affaires par mois.
 */
public record CommandeCreee(
        @JsonProperty("commande_id") Long commandeId,
        @JsonProperty("client_id") Long clientId,
        String produit,
        double montant,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate date) {
}
