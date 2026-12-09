package fr.cytech.projet.hamtim.philosophe.graphe;

import java.util.Random;

/** Graphe orienté : arcs[i] = {u, v} est un arc de u vers v. Contient aussi les versions séquentielles (référence). */
public record Graphe(int noeuds, int[][] arcs) {

    /** Graphe aléatoire reproductible (même graine, même graphe), sans arc u → u. */
    public static Graphe aleatoire(int noeuds, int nbArcs, long graine) {
        if (noeuds < 2 || nbArcs < 0) {
            throw new IllegalArgumentException("il faut au moins 2 nœuds et un nombre d'arcs positif");
        }
        Random hasard = new Random(graine);
        int[][] arcs = new int[nbArcs][];
        for (int i = 0; i < nbArcs; i++) {
            int u = hasard.nextInt(noeuds);
            int v = hasard.nextInt(noeuds - 1);
            if (v >= u) {
                v++;
            }
            arcs[i] = new int[] {u, v};
        }
        return new Graphe(noeuds, arcs);
    }

    /** Premier nœud de la partition k quand on coupe les nœuds en « parts » intervalles contigus. */
    public static int debut(int k, int parts, int noeuds) {
        return (int) ((long) k * noeuds / parts);
    }

    /** Pour chaque nœud, le numéro de sa partition. */
    public static int[] partitions(int noeuds, int parts) {
        int[] partition = new int[noeuds];
        for (int k = 0; k < parts; k++) {
            for (int v = debut(k, parts, noeuds); v < debut(k + 1, parts, noeuds); v++) {
                partition[v] = k;
            }
        }
        return partition;
    }

    /** Séquentiel : degré = nombre d'arcs qui touchent le nœud (entrants et sortants). */
    public int[] degres() {
        int[] degres = new int[noeuds];
        for (int[] a : arcs) {
            degres[a[0]]++;
            degres[a[1]]++;
        }
        return degres;
    }

    /** Séquentiel : parcours en largeur depuis s. */
    public boolean accessible(int s, int t) {
        // successeurs de chaque nœud rangés à la suite : ceux de u sont cible[premier[u]] ... cible[premier[u+1] - 1]
        int[] premier = new int[noeuds + 1];
        for (int[] a : arcs) {
            premier[a[0] + 1]++;
        }
        for (int u = 0; u < noeuds; u++) {
            premier[u + 1] += premier[u];
        }
        int[] cible = new int[arcs.length];
        int[] place = premier.clone();
        for (int[] a : arcs) {
            cible[place[a[0]]++] = a[1];
        }
        boolean[] vu = new boolean[noeuds];
        int[] file = new int[noeuds];
        int tete = 0, queue = 0;
        file[queue++] = s;
        vu[s] = true;
        while (tete < queue && !vu[t]) {
            int u = file[tete++];
            for (int i = premier[u]; i < premier[u + 1]; i++) {
                if (!vu[cible[i]]) {
                    vu[cible[i]] = true;
                    file[queue++] = cible[i];
                }
            }
        }
        return vu[t];
    }
}
