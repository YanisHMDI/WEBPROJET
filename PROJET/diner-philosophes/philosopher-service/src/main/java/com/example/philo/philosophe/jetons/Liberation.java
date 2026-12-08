package com.example.philo.philosophe.jetons;

/** « J'ai fini de manger » : la demande du philosophe datée « demande » est servie, on peut l'oublier. */
public record Liberation(int philosophe, long demande, long horloge) {
}
