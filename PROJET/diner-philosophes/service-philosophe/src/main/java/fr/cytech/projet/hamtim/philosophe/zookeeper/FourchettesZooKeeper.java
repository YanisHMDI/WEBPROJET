package fr.cytech.projet.hamtim.philosophe.zookeeper;

import fr.cytech.projet.hamtim.philosophe.Fourchettes;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.imps.CuratorFrameworkState;
import org.apache.curator.framework.recipes.locks.InterProcessMultiLock;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Partie 3.4 : verrous distribués ZooKeeper (recette « lock » d'Apache Curator), un verrou par fourchette.
 * <ul>
 *   <li>Même règle d'attribution qu'en 3.3 (Fi + une fourchette au hasard), pour comparer à conditions égales.</li>
 *   <li>Les deux verrous sont pris dans l'ordre croissant : pas d'attente circulaire, donc pas d'interblocage.</li>
 *   <li>Chaque verrou est une file de nœuds séquentiels : premier arrivé, premier servi, donc pas de famine.</li>
 *   <li>Ces nœuds sont éphémères : si un philosophe tombe, sa session expire et ses verrous sont libérés.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "ZOOKEEPER")
public class FourchettesZooKeeper implements Fourchettes, DisposableBean {

    static final String CHEMIN = "/philosophes/fourchettes/F";

    private final CuratorFramework client;
    private final int id;
    private final int n;
    private InterProcessMultiLock verrou;

    @Autowired // deux constructeurs : on indique à Spring lequel utiliser
    public FourchettesZooKeeper(@Value("${philo.zookeeper}") String adresse, @Value("${philo.id}") int id,
                                @Value("${philo.nombre}") int n) {
        this(CuratorFrameworkFactory.newClient(adresse, new ExponentialBackoffRetry(500, 5)), id, n);
    }

    FourchettesZooKeeper(CuratorFramework client, int id, int n) {
        this.client = client;
        this.id = id;
        this.n = n;
        if (client.getState() == CuratorFrameworkState.LATENT) {
            client.start();
        }
    }

    @Override
    public List<Integer> prendre() throws InterruptedException {
        return prendre(Fourchettes.tirer(id, n));
    }

    List<Integer> prendre(List<Integer> fourchettes) throws InterruptedException {
        List<Integer> triees = fourchettes.stream().sorted().toList();
        InterProcessMultiLock deuxVerrous = new InterProcessMultiLock(client, triees.stream().map(f -> CHEMIN + f).toList());
        try {
            deuxVerrous.acquire();                   // bloque jusqu'à obtenir les deux, dans l'ordre de la liste
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("ZooKeeper : " + e.getMessage(), e);
        }
        verrou = deuxVerrous;
        return triees;
    }

    @Override
    public void rendre() {
        if (verrou == null) {
            return;
        }
        try {
            verrou.release();
        } catch (Exception e) {
            throw new IllegalStateException("ZooKeeper : " + e.getMessage(), e);
        } finally {
            verrou = null;
        }
    }

    @Override
    public void destroy() {
        client.close();
    }
}
