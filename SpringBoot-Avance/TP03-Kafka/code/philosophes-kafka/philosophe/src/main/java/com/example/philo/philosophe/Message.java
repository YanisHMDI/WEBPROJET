package com.example.philo.philosophe;

/**
 * Message échangé sur Kafka.
 * type : DEMANDE, LIBERATION ou FIN (philosophe → superviseur), ACCORD (superviseur → philosophe).
 * demandeId : identifie la demande, pour qu'un philosophe reconnaisse l'accord qui lui répond.
 */
public record Message(int philosophe, String type, String demandeId) {
}
