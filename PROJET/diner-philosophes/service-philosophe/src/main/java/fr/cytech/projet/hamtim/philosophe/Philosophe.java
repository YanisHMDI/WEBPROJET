package fr.cytech.projet.hamtim.philosophe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** La boucle infinie du philosophe : penser → avoir faim → manger → penser… */
@Component
public class Philosophe {

    private static final Logger log = LoggerFactory.getLogger(Philosophe.class);

    private final int id;
    private final long dureeMaxMs;
    private final String mode;
    private final Fourchettes fourchettes;
    private final EnvoiAuMoniteur moniteur;
    private final HorlogeLamport horloge;

    public Philosophe(@Value("${philo.id}") int id, @Value("${philo.duree-max-ms:1000}") long dureeMaxMs,
                      @Value("${philo.mode:GATES}") String mode,
                      Fourchettes fourchettes, EnvoiAuMoniteur moniteur, HorlogeLamport horloge) {
        this.id = id;
        this.dureeMaxMs = dureeMaxMs;
        this.mode = mode;
        this.fourchettes = fourchettes;
        this.moniteur = moniteur;
        this.horloge = horloge;
    }

    /** Tourne jusqu'à l'arrêt du service. Une erreur (superviseur injoignable…) n'arrête pas la boucle. */
    public void vivre() {
        log.info("P{} s'installe à table (mode {})", id, mode);
        while (!Thread.currentThread().isInterrupted()) {
            try {
                unRepas();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                log.warn("P{} : repas interrompu ({}), nouvel essai dans 1 s", id, e.getMessage());
                dormir(1000);
            }
        }
    }

    /** Un tour de boucle. */
    void unRepas() throws InterruptedException {
        log.info("P{} pense", id);
        pause();
        publier("HUNGRY", List.of());
        log.info("P{} a faim", id);
        List<Integer> tenues = fourchettes.prendre();
        publier("EATING", tenues);
        log.info("P{} mange {}", id, tenues.isEmpty() ? "" : "avec " + tenues.stream().map(f -> "F" + f).toList());
        pause();
        publier("DONE", tenues);          // avant de rendre les fourchettes : voir EnvoiAuMoniteur.publier
        fourchettes.rendre();
    }

    private void publier(String type, List<Integer> tenues) {
        moniteur.publier(new Evenement(id, type, horloge.tic(), tenues, mode));
    }

    /** Durée aléatoire entre la moitié du maximum et le maximum. */
    private void pause() throws InterruptedException {
        if (dureeMaxMs > 0) {
            Thread.sleep(ThreadLocalRandom.current().nextLong(dureeMaxMs / 2, dureeMaxMs + 1));
        }
    }

    private void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
