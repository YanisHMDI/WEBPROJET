package fr.cytech.projet.hamtim.philosophe;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HorlogeLamportTest {

    @Test
    void unEvenementLocalAvanceDeUn() {
        HorlogeLamport h = new HorlogeLamport();
        assertThat(h.tic()).isEqualTo(1);
        assertThat(h.tic()).isEqualTo(2);
    }

    @Test
    void uneReceptionPrendLeMaximumPlusUn() {
        HorlogeLamport h = new HorlogeLamport();
        h.tic();
        assertThat(h.recevoir(10)).isEqualTo(11);     // message venu « du futur » : on rattrape
        assertThat(h.recevoir(3)).isEqualTo(12);      // message ancien : on avance quand même
    }
}
