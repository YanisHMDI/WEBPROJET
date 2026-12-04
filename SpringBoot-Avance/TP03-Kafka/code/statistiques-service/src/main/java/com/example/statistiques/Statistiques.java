package com.example.statistiques;

import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Map;
import java.util.TreeMap;

/** Nombre de commandes par produit et chiffre d'affaires par mois. */
@Component
public class Statistiques {

    private final Map<String, Long> commandesParProduit = new TreeMap<>();
    private final Map<YearMonth, Double> chiffreAffairesParMois = new TreeMap<>();

    public synchronized void ajouter(CommandeCreee commande) {
        commandesParProduit.merge(commande.produit().toLowerCase(), 1L, Long::sum);
        chiffreAffairesParMois.merge(YearMonth.from(commande.date()), commande.montant(), Double::sum);
    }

    public synchronized long commandesPour(String produit) {
        return commandesParProduit.getOrDefault(produit.toLowerCase(), 0L);
    }

    public synchronized double chiffreAffaires(YearMonth mois) {
        return chiffreAffairesParMois.getOrDefault(mois, 0.0);
    }

    public synchronized Map<String, Object> resume() {
        Map<String, Double> parMois = new TreeMap<>();
        chiffreAffairesParMois.forEach((m, ca) -> parMois.put(m.toString(), ca));
        return Map.of("commandesParProduit", new TreeMap<>(commandesParProduit), "chiffreAffairesParMois", parMois);
    }
}
