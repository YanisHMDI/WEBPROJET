package com.example.philo.philosophe;

/** Ce dont le philosophe a besoin du superviseur (interface : on peut la simuler dans les tests). */
public interface Superviseur {

    boolean demander(int philosophe);

    void liberer(int philosophe);

    void fin(int philosophe);
}
