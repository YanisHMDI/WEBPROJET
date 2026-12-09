package fr.cytech.projet.hamtim.philosophe;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Lance la boucle du philosophe dans son propre thread : le serveur web reste libre de recevoir des messages. */
@Component
@ConditionalOnProperty(name = "philo.demarrage-auto", havingValue = "true", matchIfMissing = true)
public class Demarrage implements ApplicationRunner, DisposableBean {

    private final Philosophe philosophe;
    private Thread boucle;

    public Demarrage(Philosophe philosophe) {
        this.philosophe = philosophe;
    }

    @Override
    public void run(ApplicationArguments args) {
        boucle = new Thread(philosophe::vivre, "philosophe");
        boucle.start();
    }

    /** À l'arrêt du service. */
    @Override
    public void destroy() {
        if (boucle != null) {
            boucle.interrupt();
        }
    }
}
