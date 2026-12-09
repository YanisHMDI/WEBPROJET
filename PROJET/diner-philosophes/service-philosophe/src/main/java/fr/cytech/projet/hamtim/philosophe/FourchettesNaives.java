package fr.cytech.projet.hamtim.philosophe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Partie 2 : implémentation naïve. Le philosophe demande au superviseur si sa fourchette gauche est disponible,
 * la prend, puis recommence pour la droite. Il garde la première pendant qu'il attend la seconde.
 * Failles (voir TableNaiveTest du superviseur) : interblocage, double attribution, famine.
 */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "NAIF")
public class FourchettesNaives implements Fourchettes {

    private final ClientSuperviseur superviseur;
    private final int id;
    private final int gauche;
    private final int droite;

    public FourchettesNaives(ClientSuperviseur superviseur, @Value("${philo.id}") int id, @Value("${philo.nombre}") int n) {
        this.superviseur = superviseur;
        this.id = id;
        this.gauche = id;
        this.droite = (id + 1) % n;
    }

    @Override
    public List<Integer> prendre() throws InterruptedException {
        for (int f : new int[] {gauche, droite}) {
            while (!superviseur.disponible(f)) {
                Thread.sleep(50);                    // pas libre : on redemande un peu plus tard
            }
            superviseur.prendre(f, id);              // la réponse « libre » a pu devenir fausse entre-temps
        }
        return List.of(gauche, droite);
    }

    @Override
    public void rendre() {
        superviseur.liberer(gauche, id);
        superviseur.liberer(droite, id);
    }
}
