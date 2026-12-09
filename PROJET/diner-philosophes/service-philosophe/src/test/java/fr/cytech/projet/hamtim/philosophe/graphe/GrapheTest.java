package fr.cytech.projet.hamtim.philosophe.graphe;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class GrapheTest {

    @Test
    void memeGraineMemeGrapheEtPasDeBoucle() {
        Graphe a = Graphe.aleatoire(50, 200, 7);
        Graphe b = Graphe.aleatoire(50, 200, 7);
        assertThat(a.arcs()).isDeepEqualTo(b.arcs());
        assertThat(Arrays.stream(a.arcs())).allMatch(arc -> arc[0] != arc[1]);
    }

    @Test
    void degresEtAccessibiliteSequentiels() {
        Graphe g = new Graphe(5, new int[][] {{0, 1}, {1, 2}, {3, 4}});
        assertThat(g.degres()).containsExactly(1, 2, 1, 1, 1);
        assertThat(g.accessible(0, 2)).isTrue();
        assertThat(g.accessible(2, 0)).isFalse();             // graphe orienté
        assertThat(g.accessible(0, 4)).isFalse();
    }

    @Test
    void lesPartitionsCouvrentTousLesNoeuds() {
        assertThat(Graphe.partitions(10, 3)).containsExactly(0, 0, 0, 1, 1, 1, 2, 2, 2, 2);
    }

    /** Un arc entre deux partitions est envoyé aux deux, mais chaque extrémité n'est comptée qu'une fois. */
    @Test
    void pasDeDoubleComptagePourLesArcsEntrePartitions() {
        int[][] arcs = {{0, 3}, {1, 2}};                      // les deux arcs relient la partition [0,2) à [2,4)
        int[] premiere = new TacheDegres(0, 2, arcs).calculer();
        int[] seconde = new TacheDegres(2, 4, arcs).calculer();
        int[] rassembles = new int[4];
        System.arraycopy(premiere, 0, rassembles, 0, 2);
        System.arraycopy(seconde, 0, rassembles, 2, 2);
        assertThat(rassembles).containsExactly(new Graphe(4, arcs).degres());
        assertThat(Arrays.stream(rassembles).sum()).isEqualTo(2 * arcs.length);
    }
}
