package fr.cytech.projet.hamtim.philosophe;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** Partie 1 : philosophes gâtés. Aucune ressource partagée, tous peuvent manger en même temps. */
@Component
@ConditionalOnProperty(name = "philo.mode", havingValue = "GATES", matchIfMissing = true)
public class SansFourchettes implements Fourchettes {

    @Override
    public List<Integer> prendre() {
        return List.of();
    }

    @Override
    public void rendre() {
    }
}
