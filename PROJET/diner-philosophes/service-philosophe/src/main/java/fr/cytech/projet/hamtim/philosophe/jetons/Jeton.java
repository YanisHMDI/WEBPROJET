package fr.cytech.projet.hamtim.philosophe.jetons;

/**
 * Le jeton d'une fourchette, envoyé par le philosophe « de ».
 * version : augmentée à chaque transfert, pour reconnaître un message reçu deux fois (retransmission).
 */
public record Jeton(int fourchette, long version, int de, long horloge) {
}
