package fr.cytech.projet.hamtim.philosophe.zookeeper;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.RetryOneTime;
import org.apache.curator.test.TestingServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static org.assertj.core.api.Assertions.assertThat;

/** Partie 3.4 : verrous ZooKeeper, avec un vrai serveur ZooKeeper lancé dans le test (curator-test). */
class FourchettesZooKeeperTest {

    static TestingServer zookeeper;

    @BeforeAll
    static void demarrer() throws Exception {
        zookeeper = new TestingServer(true);
    }

    @AfterAll
    static void arreter() throws Exception {
        zookeeper.close();
    }

    static CuratorFramework client() {
        return CuratorFrameworkFactory.newClient(zookeeper.getConnectString(), new RetryOneTime(100));
    }

    /** 5 philosophes (un client ZooKeeper chacun) qui ont faim en même temps : jamais une fourchette partagée. */
    @Test
    void exclusionMutuelleEtPasDInterblocage() throws Exception {
        int n = 5, repas = 30;
        List<FourchettesZooKeeper> philos = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            philos.add(new FourchettesZooKeeper(client(), i, n));
        }
        AtomicIntegerArray mangeurs = new AtomicIntegerArray(n);
        AtomicInteger violations = new AtomicInteger();
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService tables = Executors.newFixedThreadPool(n);
        for (int i = 0; i < n; i++) {
            FourchettesZooKeeper philo = philos.get(i);
            tables.submit(() -> {
                depart.await();
                for (int r = 0; r < repas; r++) {
                    List<Integer> f = philo.prendre();
                    f.forEach(x -> {
                        if (mangeurs.incrementAndGet(x) > 1) {
                            violations.incrementAndGet();
                        }
                    });
                    Thread.sleep(1);
                    f.forEach(mangeurs::decrementAndGet);
                    philo.rendre();
                }
                return null;
            });
        }
        depart.countDown();
        tables.shutdown();
        assertThat(tables.awaitTermination(60, TimeUnit.SECONDS)).as("pas d'interblocage").isTrue();
        assertThat(violations.get()).isZero();
        philos.forEach(FourchettesZooKeeper::destroy);
    }

    /** Panne : les verrous d'un philosophe qui s'arrête sont libérés (nœuds éphémères), les autres continuent. */
    @Test
    void lesVerrousDUnPhilosopheEnPanneSontLiberes() throws Exception {
        FourchettesZooKeeper p0 = new FourchettesZooKeeper(client(), 0, 5);
        FourchettesZooKeeper p1 = new FourchettesZooKeeper(client(), 1, 5);
        p0.prendre(List.of(0, 1));                           // P0 mange avec F0 et F1…

        CompletableFuture<List<Integer>> repasDeP1 = CompletableFuture.supplyAsync(() -> {
            try {
                List<Integer> f = p1.prendre(List.of(1, 2)); // …P1 attend F1
                p1.rendre();                                 // (même thread que prendre : exigé par Curator)
                return f;
            } catch (InterruptedException e) {
                throw new CompletionException(e);
            }
        });
        Thread.sleep(500);
        assertThat(repasDeP1).isNotDone();

        p0.destroy();                                        // P0 tombe sans rendre ses fourchettes

        assertThat(repasDeP1.get(10, TimeUnit.SECONDS)).containsExactly(1, 2);
        p1.destroy();
    }
}
