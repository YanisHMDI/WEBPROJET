package fr.cytech.projet.hamtim.philosophe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Parties 3.1 et 3.2 : le philosophe demande ses deux fourchettes Fi et Fi+1 en une seule requête.
 * Le superviseur accorde les deux ou refuse ; en cas de refus, on redemande un peu plus tard.
 * Que la vérification soit protégée par un verrou ou non se règle côté superviseur (superviseur.verrou).
 */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "PAIRE")
public class FourchettesParPaire implements Fourchettes {

    private final ClientSuperviseur superviseur;
    private final int id;
    private final int n;

    public FourchettesParPaire(ClientSuperviseur superviseur, @Value("${philo.id}") int id, @Value("${philo.nombre}") int n) {
        this.superviseur = superviseur;
        this.id = id;
        this.n = n;
    }

    @Override
    public List<Integer> prendre() throws InterruptedException {
        while (!superviseur.demanderPaire(id)) {
            Thread.sleep(50);
        }
        return List.of(id, (id + 1) % n);
    }

    @Override
    public void rendre() {
        superviseur.libererPaire(id);
    }
}
