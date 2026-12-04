package com.example.statistiques;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

/** Copie locale de l'événement : le consommateur ne dépend pas du code du producteur, seulement du format JSON. */
public record CommandeCreee(
        @JsonProperty("commande_id") Long commandeId,
        @JsonProperty("client_id") Long clientId,
        String produit,
        double montant,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate date) {
}
