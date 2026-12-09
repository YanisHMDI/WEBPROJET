package fr.cytech.projet.hamtim.philosophe.jetons;

import fr.cytech.projet.hamtim.philosophe.HorlogeLamport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Partie 3.3 : protocole distribué par jetons, sans superviseur. Une instance par philosophe.
 *
 * <p>Ce que chaque philosophe connaît :</p>
 * <ul>
 *   <li>{@code jetons} : les fourchettes dont il détient le jeton (au départ, Pi détient celui de Fi) ;</li>
 *   <li>{@code file} : les demandes qu'il a reçues, de la plus ancienne à la plus récente
 *       (horloge de Lamport, puis identifiant) ;</li>
 *   <li>{@code maDemande} : sa demande en cours.</li>
 * </ul>
 *
 * <p>Règles :</p>
 * <ol>
 *   <li>Avoir faim : Pi date sa demande, la range dans sa file et la diffuse à tous les autres.</li>
 *   <li>Recevoir une demande : la ranger dans la file.</li>
 *   <li>Après chaque changement, pour chaque jeton qu'il détient et n'utilise pas pour manger, Pi cherche la
 *       demande la plus ancienne qui a besoin de cette fourchette ; si ce n'est pas la sienne, il lui envoie le jeton.</li>
 *   <li>Pi mange quand il détient les deux jetons de sa demande. Après le repas, il retire sa demande et diffuse
 *       une libération pour que les autres la retirent aussi ; ses jetons repartent par la règle 3.</li>
 * </ol>
 *
 * <p>Sûreté : un jeton n'existe qu'en un exemplaire (il quitte l'expéditeur avant d'arriver au destinataire) et on ne
 * mange qu'avec les deux jetons : une fourchette n'est jamais utilisée par deux philosophes à la fois.</p>
 * <p>Pas d'interblocage : tous rangent les demandes dans le même ordre total ; la plus ancienne reçoit tous ses jetons,
 * car personne ne les lui refuse (celui qui mange les rend à la fin de son repas).</p>
 * <p>Pas de famine (équité) : une demande ne passe qu'après les demandes plus anciennes. Grâce à Lamport, un philosophe
 * qui a reçu la demande D date ses demandes suivantes après D : seul un nombre fini de demandes passe avant D,
 * et D finit par être servie. Premier arrivé, premier servi, au sens de l'horloge logique.</p>
 * <p>Messages retardés, en double ou dans le désordre : un jeton porte un numéro de version, un doublon est ignoré et ne
 * crée jamais un second jeton ; une demande déjà libérée, ou remplacée par une demande plus récente, est ignorée.</p>
 */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "JETONS")
public class ProtocoleJetons {

    private final int id;
    private final int n;
    private final HorlogeLamport horloge;
    private final Envoi envoi;

    private final Set<Integer> jetons = new TreeSet<>();
    private final long[] versions;                 // dernière version vue de chaque jeton
    private final TreeSet<Demande> file = new TreeSet<>(Demande.ORDRE);
    private final long[] liberees;                 // horloge de la dernière demande libérée de chaque philosophe
    private Demande maDemande;
    private boolean mange;
    private long messages;

    public ProtocoleJetons(@Value("${philo.id}") int id, @Value("${philo.nombre}") int n, HorlogeLamport horloge, Envoi envoi) {
        if (n < 2 || id < 0 || id >= n) {
            throw new IllegalArgumentException("philosophe " + id + " sur " + n + " : impossible");
        }
        this.id = id;
        this.n = n;
        this.horloge = horloge;
        this.envoi = envoi;
        this.versions = new long[n];
        this.liberees = new long[n];
        Arrays.fill(versions, -1);
        Arrays.fill(liberees, -1);
        versions[id] = 0;
        jetons.add(id);                            // Pi gère la fourchette Fi
    }

    /** Avoir faim : diffuse la demande, puis bloque jusqu'à détenir les deux jetons. */
    public List<Integer> prendre(List<Integer> fourchettes) throws InterruptedException {
        demander(fourchettes);
        attendre();
        return fourchettes;
    }

    synchronized void demander(List<Integer> fourchettes) {
        verifierFourchettes(fourchettes);
        if (maDemande != null) {
            throw new IllegalStateException("P" + id + " a déjà une demande en cours");
        }
        maDemande = new Demande(id, horloge.tic(), List.copyOf(fourchettes));
        file.add(maDemande);
        for (int autre = 0; autre < n; autre++) {
            if (autre != id) {
                messages++;
                envoi.demande(autre, maDemande);
            }
        }
        servir();
    }

    synchronized void attendre() throws InterruptedException {
        while (!jetons.containsAll(maDemande.fourchettes())) {
            wait();                                // réveillé par l'arrivée d'un jeton
        }
        mange = true;
    }

    /** Fin du repas : la demande est retirée partout, les jetons repartent vers les demandes en attente. */
    public synchronized void rendre() {
        if (maDemande == null) {
            return;
        }
        mange = false;
        file.remove(maDemande);
        liberees[id] = maDemande.horloge();
        Liberation liberation = new Liberation(id, maDemande.horloge(), horloge.tic());
        for (int autre = 0; autre < n; autre++) {
            if (autre != id) {
                messages++;
                envoi.liberation(autre, liberation);
            }
        }
        maDemande = null;
        servir();
    }

    public synchronized void recevoir(Demande d) {
        verifierPhilosophe(d.philosophe());
        verifierFourchettes(d.fourchettes());
        horloge.recevoir(d.horloge());
        if (d.horloge() <= liberees[d.philosophe()]) {
            return;                                // déjà servie : message en retard ou en double
        }
        // un philosophe n'a qu'une demande à la fois : une plus récente remplace l'ancienne
        file.removeIf(x -> x.philosophe() == d.philosophe() && x.horloge() < d.horloge());
        if (file.stream().anyMatch(x -> x.philosophe() == d.philosophe() && x.horloge() > d.horloge())) {
            return;                                // une demande plus récente est déjà connue
        }
        file.add(d);
        servir();
    }

    public synchronized void recevoir(Jeton j) {
        verifierFourchette(j.fourchette());
        horloge.recevoir(j.horloge());
        if (j.version() <= versions[j.fourchette()]) {
            return;                                // doublon (retransmission) : surtout pas un second jeton
        }
        versions[j.fourchette()] = j.version();
        jetons.add(j.fourchette());
        servir();
        notifyAll();
    }

    public synchronized void recevoir(Liberation l) {
        verifierPhilosophe(l.philosophe());
        horloge.recevoir(l.horloge());
        liberees[l.philosophe()] = Math.max(liberees[l.philosophe()], l.demande());
        file.removeIf(x -> x.philosophe() == l.philosophe() && x.horloge() <= l.demande());
        servir();
    }

    /** Règle 3 : chaque jeton inutilisé part vers la plus ancienne demande qui en a besoin. */
    private void servir() {
        for (int f : List.copyOf(jetons)) {
            if (mange && maDemande.fourchettes().contains(f)) {
                continue;                          // en train de manger avec : il partira après le repas
            }
            for (Demande d : file) {
                if (d.fourchettes().contains(f)) {
                    if (d.philosophe() != id) {
                        jetons.remove(f);
                        versions[f]++;
                        messages++;
                        envoi.jeton(d.philosophe(), new Jeton(f, versions[f], id, horloge.tic()));
                    }
                    break;                         // la plus ancienne qui en a besoin est servie (ou c'est la mienne)
                }
            }
        }
    }

    public synchronized Map<String, Object> etat() {
        Map<String, Object> etat = new LinkedHashMap<>();
        etat.put("id", id);
        etat.put("horloge", horloge.valeur());
        etat.put("jetons", List.copyOf(jetons));
        etat.put("mange", mange);
        etat.put("maDemande", maDemande);
        etat.put("file", List.copyOf(file));
        etat.put("messagesEnvoyes", messages);
        return etat;
    }

    synchronized Set<Integer> jetons() {
        return Set.copyOf(jetons);
    }

    synchronized List<Demande> file() {
        return List.copyOf(file);
    }

    synchronized boolean mange() {
        return mange;
    }

    private void verifierFourchettes(List<Integer> fourchettes) {
        if (fourchettes == null || fourchettes.size() != 2 || Objects.equals(fourchettes.get(0), fourchettes.get(1))) {
            throw new IllegalArgumentException("il faut deux fourchettes différentes : " + fourchettes);
        }
        fourchettes.forEach(this::verifierFourchette);
    }

    private void verifierFourchette(Integer f) {
        if (f == null || f < 0 || f >= n) {
            throw new IllegalArgumentException("fourchette inconnue : " + f);
        }
    }

    private void verifierPhilosophe(int p) {
        if (p < 0 || p >= n) {
            throw new IllegalArgumentException("philosophe inconnu : " + p);
        }
    }
}
