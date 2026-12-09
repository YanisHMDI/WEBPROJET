package fr.cytech.projet.hamtim.philosophe.jetons;

import fr.cytech.projet.hamtim.philosophe.Evenement;
import fr.cytech.projet.hamtim.philosophe.Philosophe;
import fr.cytech.projet.hamtim.philosophe.ApplicationPhilosophe;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Partie 4 : tests d'intégration, de concurrence et de résilience du protocole à jetons.
 *
 * <p>5 service-philosophe en mode JETONS, chacun dans son propre contexte Spring Boot : vrai serveur web, vrais
 * messages HTTP, vraie retransmission (Resilience4j). Les événements partent dans un Kafka embarqué
 * (spring-kafka-test) ; à la fin, le test relit la trace d'exécution et l'analyse.</p>
 */
@EmbeddedKafka(topics = ApplicationPhilosophe.TOPIC, partitions = 1)
class JetonsIntegrationTest {

    static final int N = 5;
    static String kafka;

    final Map<Integer, ConfigurableApplicationContext> contextes = new TreeMap<>();
    final List<Thread> boucles = new ArrayList<>();

    @BeforeAll
    static void kafka(EmbeddedKafkaBroker broker) {
        kafka = broker.getBrokersAsString();
    }

    /** Concurrence : les 5 philosophes ont faim en même temps (repas de 10 à 20 ms), pendant 6 s. */
    @Test
    void cinqPhilosophesAffamesEnMemeTemps() throws Exception {
        long debut = finDuTopic();
        int[] ports = ports();
        for (int i = 0; i < N; i++) {
            demarrer(i, ports);
        }
        lancer(0, 1, 2, 3, 4);
        Thread.sleep(6000);
        arreterTout();

        Analyse a = analyser(lireEvenements(debut));
        a.afficher("affamés en même temps");
        a.verifierSuretEtVivacite();
        assertThat(a.equite()).as("équité (repas du moins servi / du plus servi)").isGreaterThan(0.5);
    }

    /** Résilience : chaque message est retardé de 0 à 30 ms, ils arrivent donc souvent dans le désordre. */
    @Test
    void messagesRetardesEtDansLeDesordre() throws Exception {
        long debut = finDuTopic();
        int[] ports = ports();
        for (int i = 0; i < N; i++) {
            demarrer(i, ports, "--philo.reseau.delai-max-ms=30");
        }
        lancer(0, 1, 2, 3, 4);
        Thread.sleep(6000);
        arreterTout();

        Analyse a = analyser(lireEvenements(debut));
        a.afficher("messages retardés");
        a.verifierSuretEtVivacite();
    }

    /**
     * Résilience : P4 est injoignable pendant 2 s (communication interrompue). Les messages qui lui sont destinés
     * sont retransmis ; à son arrivée, il les reçoit et le système repart, sans conflit.
     */
    @Test
    void unPhilosopheInjoignablePuisDeRetour() throws Exception {
        long debut = finDuTopic();
        int[] ports = ports();
        for (int i = 0; i < N - 1; i++) {
            demarrer(i, ports);
        }
        lancer(0, 1, 2, 3);
        Thread.sleep(2000);
        demarrer(4, ports);
        lancer(4);
        Thread.sleep(5000);
        arreterTout();

        Analyse a = analyser(lireEvenements(debut));
        a.afficher("P4 injoignable pendant 2 s");
        a.verifierSuretEtVivacite();
    }

    // ------------------------------------------------------------------ analyse de la trace

    /** Trace lue dans l'ordre du topic (une seule partition : l'ordre dans lequel les événements ont été écrits). */
    record Analyse(int[] repas, int conflits, int incoherencesLamport, int evenements) {

        double equite() {
            int max = Arrays.stream(repas).max().orElse(0);
            return max == 0 ? 0 : (double) Arrays.stream(repas).min().orElse(0) / max;
        }

        void afficher(String scenario) {
            System.out.printf("[%s] %d événements, repas par philosophe %s, équité %.2f, conflits %d, incohérences Lamport %d%n",
                    scenario, evenements, Arrays.toString(repas), equite(), conflits, incoherencesLamport);
        }

        void verifierSuretEtVivacite() {
            assertThat(conflits).as("fourchette utilisée par deux philosophes en même temps").isZero();
            assertThat(incoherencesLamport).as("historique incohérent avec les horloges de Lamport").isZero();
            assertThat(Arrays.stream(repas).min().orElse(0)).as("chaque philosophe a mangé (ni interblocage ni famine)")
                    .isGreaterThanOrEqualTo(5);
        }
    }

    static Analyse analyser(List<Evenement> evenements) {
        int[] repas = new int[N];
        int conflits = 0, incoherences = 0;
        long[] derniere = new long[N];
        Map<Integer, Integer> mangeur = new HashMap<>();     // fourchette -> philosophe qui mange avec
        Map<Integer, Long> rendue = new HashMap<>();         // fourchette -> horloge du DONE de son dernier utilisateur
        for (Evenement e : evenements) {
            int p = e.philosophe();
            if (e.horloge() <= derniere[p]) {
                incoherences++;                              // l'horloge d'un philosophe ne recule jamais
            }
            derniere[p] = e.horloge();
            switch (e.type()) {
                case "EATING" -> {
                    for (int f : e.fourchettes()) {
                        Integer autre = mangeur.put(f, p);
                        if (autre != null && autre != p) {
                            conflits++;
                        }
                        if (rendue.containsKey(f) && e.horloge() <= rendue.get(f)) {
                            incoherences++;                  // le repas suivant doit être daté après le précédent
                        }
                    }
                }
                case "DONE" -> {
                    repas[p]++;
                    for (int f : e.fourchettes()) {
                        mangeur.remove(f, p);
                        rendue.put(f, e.horloge());
                    }
                }
                default -> {
                }
            }
        }
        return new Analyse(repas, conflits, incoherences, evenements.size());
    }

    // ------------------------------------------------------------------ outils

    void demarrer(int id, int[] ports, String... autres) {
        String adresses = IntStream.of(ports).mapToObj(p -> "http://localhost:" + p).collect(Collectors.joining(","));
        List<String> args = new ArrayList<>(List.of(
                "--server.port=" + ports[id],
                "--philo.id=" + id,
                "--philo.nombre=" + N,
                "--philo.mode=JETONS",
                "--philo.duree-max-ms=20",
                "--philo.demarrage-auto=false",
                "--philo.adresses=" + adresses,
                "--spring.kafka.bootstrap-servers=" + kafka,
                "--resilience4j.retry.instances.messages.wait-duration=100ms",
                "--resilience4j.retry.instances.messages.max-attempts=100",
                "--logging.level.fr.cytech=warn"));
        args.addAll(List.of(autres));
        contextes.put(id, new SpringApplicationBuilder(ApplicationPhilosophe.class).run(args.toArray(String[]::new)));
    }

    /** Lance les boucles de ces philosophes au même instant. */
    void lancer(int... ids) {
        CountDownLatch depart = new CountDownLatch(1);
        for (int id : ids) {
            Philosophe philosophe = contextes.get(id).getBean(Philosophe.class);
            Thread boucle = new Thread(() -> {
                try {
                    depart.await();
                    philosophe.vivre();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "P" + id);
            boucle.start();
            boucles.add(boucle);
        }
        depart.countDown();
    }

    @AfterEach
    void arreterTout() throws InterruptedException {
        boucles.forEach(Thread::interrupt);
        for (Thread boucle : boucles) {
            boucle.join(5000);
        }
        boucles.clear();
        contextes.values().forEach(ConfigurableApplicationContext::close);
        contextes.clear();
    }

    static int[] ports() throws IOException {
        int[] ports = new int[N];
        for (int i = 0; i < N; i++) {
            try (ServerSocket s = new ServerSocket(0)) {
                ports[i] = s.getLocalPort();
            }
        }
        return ports;
    }

    static long finDuTopic() {
        TopicPartition partition = new TopicPartition(ApplicationPhilosophe.TOPIC, 0);
        try (Consumer<String, Evenement> c = consommateur()) {
            return c.endOffsets(List.of(partition)).get(partition);
        }
    }

    static List<Evenement> lireEvenements(long depuis) {
        TopicPartition partition = new TopicPartition(ApplicationPhilosophe.TOPIC, 0);
        try (Consumer<String, Evenement> c = consommateur()) {
            c.assign(List.of(partition));
            c.seek(partition, depuis);
            long fin = c.endOffsets(List.of(partition)).get(partition);
            List<Evenement> evenements = new ArrayList<>();
            while (c.position(partition) < fin) {
                c.poll(Duration.ofMillis(500)).forEach(r -> evenements.add(r.value()));
            }
            return evenements;
        }
    }

    static Consumer<String, Evenement> consommateur() {
        Map<String, Object> proprietes = KafkaTestUtils.consumerProps(kafka, "analyse", "false");
        return new DefaultKafkaConsumerFactory<>(proprietes, new StringDeserializer(),
                new JsonDeserializer<>(Evenement.class, false)).createConsumer();
    }
}
