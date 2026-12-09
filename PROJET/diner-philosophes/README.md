# Le dîner des philosophes en micro-services

Spring Boot 3.3, Java 17. Le sujet est dans [sujet.pdf](sujet.pdf) ; le rapport technique dans
[documentation/rapport-technique.md](documentation/rapport-technique.md).

| Service | Rôle | Port en local |
|---|---|---|
| `service-moniteur` | reçoit les événements HUNGRY / EATING / DONE (Kafka), reconstruit l'historique avec les horloges de Lamport, détecte les conflits, tableau de bord | 8080 |
| `service-superviseur` | superviseur naïf (partie 2) et superviseur « deux fourchettes à la fois » sans / avec verrou (3.1 / 3.2) | 8090 |
| `service-philosophe` | un philosophe (5 instances) : boucle penser → avoir faim → manger, protocole à jetons (3.3), verrous ZooKeeper (3.4), maître–ouvrier (5) | 8100 à 8104 |

Le mode d'un philosophe (`philo.mode`) choisit la partie : `GATES` (1), `NAIF` (2), `PAIRE` (3.1 et 3.2), `JETONS` (3.3), `ZOOKEEPER` (3.4).

## Arborescence

```
diner-philosophes/
├── service-moniteur/      le moniteur et son tableau de bord
├── service-superviseur/   le superviseur des fourchettes (parties 2, 3.1, 3.2)
├── service-philosophe/    le philosophe (parties 1 à 3 et 5)
│   └── src/main/java/fr/cytech/projet/hamtim/philosophe/
│       ├── jetons/        protocole à jetons (3.3)
│       ├── zookeeper/     verrous ZooKeeper (3.4)
│       └── graphe/        maître–ouvrier sur un graphe (5)
├── kubernetes/            déploiement Kubernetes (partie jouée : choix-de-la-partie.yaml)
├── documentation/         rapport technique
├── pom.xml                projet Maven qui regroupe les trois services
├── Dockerfile             construit l'image de chaque service
├── docker-compose.yml     tout le dîner dans Docker
├── lancer.sh, arreter.sh  lancer / arrêter une partie sur la machine
└── mesurer-graphe.sh      mesures de la partie 5
```

Le code Java des trois services est dans le paquet `fr.cytech.projet.hamtim`.

## Prérequis

Java 17, Maven 3.9, Docker (pour Kafka et ZooKeeper), `curl` et `jq`.

## Lancer une partie

```bash
./lancer.sh 3.3      # 1 | 2 | 3.1 | 3.2 | 3.3 | 3.4
```

Le script démarre Kafka et ZooKeeper dans Docker, construit les jars, puis lance le moniteur, le superviseur
(parties 2, 3.1, 3.2) et les cinq philosophes sur la machine.

- Tableau de bord : http://localhost:8080 (état de chaque philosophe, conflits, historique trié par horloge de Lamport)
- Même état en JSON : http://localhost:8080/api/etat
- Journaux : `logs/`
- Arrêt : `./arreter.sh`

État interne utile pendant une démonstration :

```bash
curl localhost:8090/etat               # superviseur : propriétaire de chaque fourchette
curl localhost:8100/jetons/etat        # P0 en partie 3.3 : jetons détenus, file des demandes, horloge
```

## Tout lancer dans Docker

```bash
MODE=JETONS docker compose up -d --build     # MODE : GATES | NAIF | PAIRE | JETONS | ZOOKEEPER
MODE=PAIRE VERROU=false docker compose up -d # partie 3.1 (VERROU=true : partie 3.2)
docker compose logs -f philosophe-0
docker compose down                          # à faire avant de changer de partie
```

## Kubernetes

```bash
docker compose build             # construit les images philo/service-moniteur, philo/service-superviseur, philo/service-philosophe
# avec kind, copier les images dans le cluster (inutile avec Docker Desktop) :
# kind load docker-image philo/service-moniteur philo/service-superviseur philo/service-philosophe
kubectl apply -k kubernetes      # espace de noms « diner » ; la partie jouée est dans kubernetes/choix-de-la-partie.yaml
kubectl -n diner get pods
```

Tableau de bord : http://localhost:30080 (ou `kubectl -n diner port-forward svc/moniteur 8080:8080`).

## Tests

```bash
mvn verify          # 55 tests : unitaires, d'intégration, de concurrence et de panne
```

| Classe | Ce qui est vérifié |
|---|---|
| `TableNaiveTest` | les failles du superviseur naïf : interblocage, double attribution, libération par un autre, famine, accès concurrents |
| `TablePairesTest` | 3.1 : deux voisins mangent ensemble sans verrou ; 3.2 : jamais avec verrou (5 threads × 100 repas) |
| `ApiSuperviseurTest` | l'API REST du superviseur (MockMvc) |
| `HorlogeLamportTest`, `PhilosopheTest`, `FourchettesSuperviseurTest` | horloge logique, boucle du philosophe et appels au superviseur (Mockito) |
| `ProtocoleJetonsTest` | demandes horodatées, file, transfert des jetons, messages en double ou en retard, 5 philosophes × 200 repas sur un réseau simulé |
| `JetonsIntegrationTest` | 5 applications Spring Boot + Kafka embarqué : demandes simultanées, messages retardés, un philosophe injoignable ; la trace est relue et analysée |
| `FourchettesZooKeeperTest` | 3.4 avec un vrai serveur ZooKeeper de test : exclusion mutuelle, pas d'interblocage, verrous libérés quand un philosophe tombe |
| `MoniteurTest`, `MoniteurIntegrationTest` | conflits, historique de Lamport, réception par Kafka et tableau de bord |
| `GrapheTest`, `MaitreOuvrierTest` | partie 5 : degrés, accessibilité, ouvrier absent ou trop lent |

## Partie 5 : maître–ouvrier (Master–Worker)

N'importe quel philosophe peut jouer le maître ; les autres sont ses ouvriers. Avec un dîner lancé :

```bash
curl -X POST "localhost:8100/maitre/degres?noeuds=100000&arcs=500000&ouvriers=4"
curl -X POST "localhost:8100/maitre/accessibilite?noeuds=100000&arcs=200000&source=0&cible=99999"
./mesurer-graphe.sh  # temps selon le nombre d'ouvriers et la taille du graphe
```

La réponse contient le résultat, s'il est identique au calcul séquentiel (`correct`), les deux temps et le nombre
de tâches relancées après la panne ou le retard d'un ouvrier (`relances`).
