package fr.cytech.projet.hamtim.philosophe.jetons;

import fr.cytech.projet.hamtim.philosophe.Fourchettes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** Partie 3.3 : les fourchettes s'obtiennent par le protocole à jetons, sans superviseur. */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "JETONS")
public class FourchettesJetons implements Fourchettes {

    private final ProtocoleJetons protocole;
    private final int id;
    private final int n;

    public FourchettesJetons(ProtocoleJetons protocole, @Value("${philo.id}") int id, @Value("${philo.nombre}") int n) {
        this.protocole = protocole;
        this.id = id;
        this.n = n;
    }

    @Override
    public List<Integer> prendre() throws InterruptedException {
        return protocole.prendre(Fourchettes.tirer(id, n));
    }

    @Override
    public void rendre() {
        protocole.rendre();
    }
}
