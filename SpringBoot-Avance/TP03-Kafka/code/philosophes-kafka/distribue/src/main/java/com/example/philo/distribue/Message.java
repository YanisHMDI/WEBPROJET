package com.example.philo.distribue;

/**
 * Message entre voisins.
 * type : REQUETE (« donne-moi la fourchette f »), FOURCHETTE (« voici la fourchette f »),
 *        FIN (diffusé à tous : « j'ai fini de manger »).
 * partie : identifie le lancement, pour ignorer les messages des lancements précédents restés dans le topic.
 */
public record Message(String partie, int de, int a, String type, int fourchette) {
}
