package com.example.statistiques;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.Map;

@RestController
@RequestMapping("/statistiques")
public class StatistiquesController {

    private final Statistiques statistiques;

    public StatistiquesController(Statistiques statistiques) {
        this.statistiques = statistiques;
    }

    @GetMapping
    public Map<String, Object> resume() {
        return statistiques.resume();
    }

    /** /statistiques/produits/PC → {"produit":"PC","commandes":3} */
    @GetMapping("/produits/{produit}")
    public Map<String, Object> produit(@PathVariable String produit) {
        return Map.of("produit", produit, "commandes", statistiques.commandesPour(produit));
    }

    /** /statistiques/chiffre-affaires/2026-12 → {"mois":"2026-12","chiffreAffaires":2100.0} */
    @GetMapping("/chiffre-affaires/{mois}")
    public Map<String, Object> chiffreAffaires(@PathVariable YearMonth mois) {
        return Map.of("mois", mois.toString(), "chiffreAffaires", statistiques.chiffreAffaires(mois));
    }
}
