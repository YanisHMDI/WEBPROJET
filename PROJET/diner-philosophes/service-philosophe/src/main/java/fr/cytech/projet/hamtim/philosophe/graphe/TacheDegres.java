package fr.cytech.projet.hamtim.philosophe.graphe;

/**
 * Tâche envoyée à un ouvrier : son intervalle de nœuds [debut, fin) et les arcs qui touchent au moins un de ces nœuds.
 * Un arc entre deux partitions est envoyé aux deux ouvriers, mais chacun ne compte que l'extrémité qui lui appartient :
 * chaque extrémité est comptée une seule fois, il n'y a pas de double comptage.
 */
public record TacheDegres(int debut, int fin, int[][] arcs) {

    /** Le calcul de l'ouvrier (refait par le maître si aucun ouvrier ne répond). */
    public int[] calculer() {
        int[] degres = new int[fin - debut];
        for (int[] a : arcs) {
            for (int v : a) {
                if (v >= debut && v < fin) {
                    degres[v - debut]++;
                }
            }
        }
        return degres;
    }
}
