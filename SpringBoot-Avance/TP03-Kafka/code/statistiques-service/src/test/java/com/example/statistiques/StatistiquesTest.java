package com.example.statistiques;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class StatistiquesTest {

    @Test
    void commandesParProduitEtChiffreAffairesParMois() {
        Statistiques s = new Statistiques();
        s.ajouter(new CommandeCreee(1L, 1L, "PC", 1200, LocalDate.of(2026, 11, 3)));
        s.ajouter(new CommandeCreee(2L, 2L, "pc", 900, LocalDate.of(2026, 12, 1)));
        s.ajouter(new CommandeCreee(3L, 1L, "Souris", 20, LocalDate.of(2026, 12, 15)));

        assertThat(s.commandesPour("PC")).isEqualTo(2);
        assertThat(s.commandesPour("clavier")).isZero();
        assertThat(s.chiffreAffaires(YearMonth.of(2026, 12))).isEqualTo(920.0);
        assertThat(s.chiffreAffaires(YearMonth.of(2026, 11))).isEqualTo(1200.0);
        assertThat(s.chiffreAffaires(YearMonth.of(2026, 1))).isZero();
    }
}
