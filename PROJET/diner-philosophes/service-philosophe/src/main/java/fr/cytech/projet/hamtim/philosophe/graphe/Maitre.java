package fr.cytech.projet.hamtim.philosophe.graphe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

/**
 * Partie 5, côté maître : découpe le graphe, envoie les tâches aux autres philosophes (les ouvriers) et rassemble
 * leurs résultats.
 *
 * <p>Partitionnement : les nœuds sont coupés en intervalles contigus, un par ouvrier.</p>
 * <ul>
 *   <li>Degrés : un ouvrier reçoit son intervalle et les arcs qui touchent ses nœuds ({@link TacheDegres}).</li>
 *   <li>Accessibilité : un ouvrier reçoit une fois les arcs sortants de ses nœuds ; le maître fait ensuite un parcours
 *       en largeur niveau par niveau et demande à chaque ouvrier les successeurs des nœuds de la frontière qui sont chez lui.</li>
 * </ul>
 * <p>Pannes : si un ouvrier ne répond pas avant le délai (philo.graphe.attente-max-ms) ou renvoie une erreur, sa tâche est
 * relancée sur l'ouvrier suivant ; si aucun ne répond, le maître la calcule lui-même. Une tâche ne dépend que de ses
 * données : la relancer donne le même résultat, et on ne garde qu'un résultat par tâche. Une réponse tardive est
 * abandonnée (délai dépassé) : elle ne peut pas être comptée deux fois.</p>
 */
@Service
public class Maitre {

    private static final Logger log = LoggerFactory.getLogger(Maitre.class);

    private final RestClient http;
    private final List<String> ouvriers;            // les autres philosophes
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public Maitre(RestClient.Builder builder, @Value("${philo.adresses}") List<String> adresses,
                  @Value("${philo.id}") int id, @Value("${philo.graphe.attente-max-ms:5000}") int attenteMaxMs) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(1000);
        fabrique.setReadTimeout(attenteMaxMs);
        this.http = builder.requestFactory(fabrique).build();
        this.ouvriers = IntStream.range(0, adresses.size()).filter(i -> i != id).mapToObj(adresses::get).toList();
    }

    // ------------------------------------------------------------------ degré de chaque nœud

    public Map<String, Object> degres(Graphe g, int nbOuvriers) {
        List<String> choisis = choisir(nbOuvriers);
        int k = Math.max(1, choisis.size());
        long debut = System.nanoTime();

        // 1. partitionnement : chaque arc va à la partition de chacune de ses extrémités
        int[] partition = Graphe.partitions(g.noeuds(), k);
        List<List<int[]>> arcs = new ArrayList<>();
        for (int p = 0; p < k; p++) {
            arcs.add(new ArrayList<>());
        }
        for (int[] a : g.arcs()) {
            arcs.get(partition[a[0]]).add(a);
            if (partition[a[1]] != partition[a[0]]) {
                arcs.get(partition[a[1]]).add(a);
            }
        }

        // 2. distribution en parallèle, 3. rassemblement : chaque tâche remplit son intervalle
        int[] degres = new int[g.noeuds()];
        AtomicInteger relances = new AtomicInteger();
        List<CompletableFuture<Void>> taches = new ArrayList<>();
        for (int p = 0; p < k; p++) {
            TacheDegres tache = new TacheDegres(Graphe.debut(p, k, g.noeuds()), Graphe.debut(p + 1, k, g.noeuds()),
                    arcs.get(p).toArray(int[][]::new));
            int numero = p;
            taches.add(CompletableFuture.runAsync(() -> {
                int[] resultat = executer(numero, tache, choisis, relances);
                System.arraycopy(resultat, 0, degres, tache.debut(), resultat.length);
            }, pool));
        }
        taches.forEach(CompletableFuture::join);
        long distribue = millisecondes(debut);

        long debutSequentiel = System.nanoTime();
        int[] attendus = g.degres();
        long sequentiel = millisecondes(debutSequentiel);

        Map<String, Object> r = entete(g, choisis);
        r.put("degreMax", Arrays.stream(degres).max().orElse(0));
        r.put("correct", Arrays.equals(degres, attendus));
        return fin(r, distribue, sequentiel, relances);
    }

    /** Envoie la tâche à son ouvrier, puis aux suivants en cas d'échec ; en dernier recours, le maître la calcule. */
    private int[] executer(int numero, TacheDegres tache, List<String> choisis, AtomicInteger relances) {
        for (int essai = 0; essai < choisis.size(); essai++) {
            String ouvrier = choisis.get((numero + essai) % choisis.size());
            try {
                int[] resultat = http.post().uri(ouvrier + "/ouvrier/degres").contentType(MediaType.APPLICATION_JSON)
                        .body(tache).retrieve().body(int[].class);
                if (resultat != null && resultat.length == tache.fin() - tache.debut()) {
                    return resultat;
                }
            } catch (RestClientException e) {
                log.warn("Tâche {} : l'ouvrier {} ne répond pas ({}), elle est relancée", numero, ouvrier, e.getMessage());
            }
            relances.incrementAndGet();
        }
        log.warn("Tâche {} : aucun ouvrier disponible, le maître la calcule lui-même", numero);
        return tache.calculer();
    }

    // ------------------------------------------------------------------ accessibilité de t depuis s

    public Map<String, Object> accessibilite(Graphe g, int nbOuvriers, int s, int t) {
        if (s < 0 || s >= g.noeuds() || t < 0 || t >= g.noeuds()) {
            throw new IllegalArgumentException("source et cible doivent être entre 0 et " + (g.noeuds() - 1));
        }
        List<String> choisis = choisir(nbOuvriers);
        int k = Math.max(1, choisis.size());
        String job = UUID.randomUUID().toString();
        long debut = System.nanoTime();

        // 1. partitionnement : un arc va à la partition de son origine
        int[] partition = Graphe.partitions(g.noeuds(), k);
        List<List<int[]>> listes = new ArrayList<>();
        for (int p = 0; p < k; p++) {
            listes.add(new ArrayList<>());
        }
        for (int[] a : g.arcs()) {
            listes.get(partition[a[0]]).add(a);
        }
        int[][][] arcs = listes.stream().map(l -> l.toArray(int[][]::new)).toArray(int[][][]::new);

        // 2. chaque partition est envoyée une fois à un ouvrier (null : personne n'a répondu, le maître la garde)
        AtomicInteger relances = new AtomicInteger();
        String[] chez = new String[k];
        List<CompletableFuture<Void>> envois = new ArrayList<>();
        for (int p = 0; p < k; p++) {
            int numero = p;
            envois.add(CompletableFuture.runAsync(() -> chez[numero] = envoyerPartition(job, numero, arcs[numero], choisis, relances), pool));
        }
        envois.forEach(CompletableFuture::join);

        // 3. parcours en largeur, un niveau à la fois
        boolean[] vu = new boolean[g.noeuds()];
        vu[s] = true;
        List<Integer> frontiere = List.of(s);
        int niveaux = 0;
        while (!frontiere.isEmpty() && !vu[t]) {
            List<List<Integer>> parPartition = new ArrayList<>();
            for (int p = 0; p < k; p++) {
                parPartition.add(new ArrayList<>());
            }
            frontiere.forEach(v -> parPartition.get(partition[v]).add(v));
            List<CompletableFuture<int[]>> reponses = new ArrayList<>();
            for (int p = 0; p < k; p++) {
                if (!parPartition.get(p).isEmpty()) {
                    int numero = p;
                    int[] morceau = parPartition.get(p).stream().mapToInt(Integer::intValue).toArray();
                    reponses.add(CompletableFuture.supplyAsync(() -> successeurs(job, numero, morceau, chez, arcs[numero], relances), pool));
                }
            }
            List<Integer> suivante = new ArrayList<>();
            for (CompletableFuture<int[]> reponse : reponses) {
                for (int v : reponse.join()) {
                    if (!vu[v]) {
                        vu[v] = true;
                        suivante.add(v);
                    }
                }
            }
            frontiere = suivante;
            niveaux++;
        }
        for (int p = 0; p < k; p++) {
            if (chez[p] != null) {
                try {
                    http.delete().uri(chez[p] + "/ouvrier/partitions/{job}/{p}", job, p).retrieve().toBodilessEntity();
                } catch (RestClientException e) {
                    log.debug("Ménage impossible chez {} : {}", chez[p], e.getMessage());
                }
            }
        }
        long distribue = millisecondes(debut);

        long debutSequentiel = System.nanoTime();
        boolean attendu = g.accessible(s, t);
        long sequentiel = millisecondes(debutSequentiel);

        Map<String, Object> r = entete(g, choisis);
        r.put("source", s);
        r.put("cible", t);
        r.put("accessible", vu[t]);
        r.put("niveaux", niveaux);
        r.put("correct", vu[t] == attendu);
        return fin(r, distribue, sequentiel, relances);
    }

    private String envoyerPartition(String job, int numero, int[][] arcs, List<String> choisis, AtomicInteger relances) {
        for (int essai = 0; essai < choisis.size(); essai++) {
            String ouvrier = choisis.get((numero + essai) % choisis.size());
            try {
                http.post().uri(ouvrier + "/ouvrier/partitions/{job}/{p}", job, numero).contentType(MediaType.APPLICATION_JSON)
                        .body(arcs).retrieve().toBodilessEntity();
                return ouvrier;
            } catch (RestClientException e) {
                log.warn("Partition {} : l'ouvrier {} ne répond pas ({}), elle est confiée à un autre", numero, ouvrier, e.getMessage());
                relances.incrementAndGet();
            }
        }
        log.warn("Partition {} : aucun ouvrier disponible, le maître la traite lui-même", numero);
        return null;
    }

    private int[] successeurs(String job, int numero, int[] frontiere, String[] chez, int[][] arcs, AtomicInteger relances) {
        String ouvrier = chez[numero];
        if (ouvrier != null) {
            try {
                int[] resultat = http.post().uri(ouvrier + "/ouvrier/partitions/{job}/{p}/successeurs", job, numero)
                        .contentType(MediaType.APPLICATION_JSON).body(frontiere).retrieve().body(int[].class);
                if (resultat != null) {
                    return resultat;
                }
            } catch (RestClientException e) {
                log.warn("Partition {} : l'ouvrier {} ne répond plus ({}), le maître la reprend", numero, ouvrier, e.getMessage());
            }
            relances.incrementAndGet();
            chez[numero] = null;
        }
        Set<Integer> dansLaFrontiere = new HashSet<>();
        Arrays.stream(frontiere).forEach(dansLaFrontiere::add);
        return Arrays.stream(arcs).filter(a -> dansLaFrontiere.contains(a[0])).mapToInt(a -> a[1]).toArray();
    }

    // ------------------------------------------------------------------ outils

    private List<String> choisir(int nbOuvriers) {
        if (nbOuvriers < 1) {
            throw new IllegalArgumentException("il faut au moins un ouvrier");
        }
        return ouvriers.subList(0, Math.min(nbOuvriers, ouvriers.size()));
    }

    private static Map<String, Object> entete(Graphe g, List<String> choisis) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("noeuds", g.noeuds());
        r.put("arcs", g.arcs().length);
        r.put("ouvriers", choisis.size());
        return r;
    }

    private static Map<String, Object> fin(Map<String, Object> r, long distribue, long sequentiel, AtomicInteger relances) {
        r.put("tempsDistribueMs", distribue);
        r.put("tempsSequentielMs", sequentiel);
        r.put("relances", relances.get());
        return r;
    }

    private static long millisecondes(long debutNanos) {
        return (System.nanoTime() - debutNanos) / 1_000_000;
    }
}
