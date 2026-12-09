package fr.cytech.projet.hamtim.philosophe.jetons;

/** Envoi des messages du protocole : HTTP en vrai ({@link EnvoiHttp}), simulé avec Mockito dans les tests. */
public interface Envoi {

    void demande(int destinataire, Demande demande);

    void jeton(int destinataire, Jeton jeton);

    void liberation(int destinataire, Liberation liberation);
}
