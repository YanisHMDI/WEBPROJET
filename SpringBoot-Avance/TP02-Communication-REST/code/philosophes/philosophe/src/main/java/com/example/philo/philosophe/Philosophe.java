package com.example.philo.philosophe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadLocalRandom;

/** La boucle du philosophe : réfléchir → attendre → manger, un nombre fixé de fois, puis fin. */
public class Philosophe {

    private static final Logger log = LoggerFactory.getLogger(Philosophe.class);

    private final int id;
    private final int repas;
    private final long dureeMaxMs;
    private final Superviseur superviseur;

    public Philosophe(int id, int repas, long dureeMaxMs, Superviseur superviseur) {
        this.id = id;
        this.repas = repas;
        this.dureeMaxMs = dureeMaxMs;
        this.superviseur = superviseur;
    }

    public void vivre() throws InterruptedException {
        for (int r = 1; r <= repas; r++) {
            log.info("P{} réfléchit", id);
            pause();
            log.info("P{} attend ses fourchettes", id);
            while (!superviseur.demander(id)) {
                Thread.sleep(50); // réessaie un peu plus tard
            }
            try {
                log.info("P{} mange (repas {}/{})", id, r, repas);
                pause();
            } finally {
                superviseur.liberer(id); // toujours rendre les fourchettes, même en cas d'erreur
            }
        }
        superviseur.fin(id);
        log.info("P{} fin : il a mangé {} fois et quitte la table", id, repas);
    }

    private void pause() throws InterruptedException {
        if (dureeMaxMs > 0) {
            Thread.sleep(ThreadLocalRandom.current().nextLong(dureeMaxMs / 2, dureeMaxMs + 1));
        }
    }
}
