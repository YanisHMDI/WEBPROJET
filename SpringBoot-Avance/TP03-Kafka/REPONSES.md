# TP3 — Kafka et Spring Boot

```
code/
├── docker-compose.yml        Kafka (KRaft, localhost:9092) + Kafka UI (http://localhost:8090)
├── Dockerfile                image générique d'un micro-service (--build-arg MODULE=...)
├── pom.xml                   agrégateur : mvn verify construit et teste tout
├── commandes-service/  :8080 PRODUCTEUR : POST /commandes → topic commandes-creees
├── clients-service/    :8081 CONSOMMATEUR (clients-group) : nombre de commandes par client
├── statistiques-service/:8082 CONSOMMATEUR (statistiques-group) : commandes par produit, CA par mois
└── philosophes-kafka/
    ├── superviseur/ + philosophe/ + lancer.sh             version centralisée
    └── distribue/ + lancer-distribue.sh                    version distribuée (Chandy–Misra)
```

Tests : `cd code && mvn verify` (Kafka embarqué en mémoire, pas besoin de Docker pour les tests).

## 1.1 Installation de Kafka avec Docker

```bash
cd code
docker compose up -d     # Kafka + Kafka UI
docker ps                # kafka (healthy) 0.0.0.0:9092->9092 ; kafka-ui 0.0.0.0:8090->8080
```

- Image officielle `apache/kafka`, en mode **KRaft** : Kafka stocke lui-même ses métadonnées (plus de ZooKeeper depuis Kafka 3.3, obligatoire depuis 4.0).
- Deux *listeners* : `kafka:29092` pour les conteneurs du même réseau Docker, `localhost:9092` pour les
  programmes lancés sur la machine. Kafka renvoie au client l'adresse « annoncée » (`ADVERTISED_LISTENERS`),
  qui doit être joignable **depuis le client**.
- **Kafka UI** (<http://localhost:8090>) permet de voir topics, partitions, messages et groupes de consommateurs.

## 1.2 Architecture globale

```
                       POST /commandes
                            │
                  ┌─────────▼─────────┐
                  │ commandes-service │  producteur
                  └─────────┬─────────┘
                            │ publie (clé = client_id)
          ┌─────────────────▼──────────────────┐
          │ KAFKA  topic "commandes-creees"     │
          │   partition 0 │ partition 1 │ partition 2
          └───────┬───────────────────┬────────┘
     group "clients-group"     group "statistiques-group"
          │                           │
 ┌────────▼────────┐        ┌─────────▼──────────┐
 │ clients-service │        │ statistiques-service│
 └─────────────────┘        └────────────────────┘
```

Le producteur **ne connaît pas** ses consommateurs : aucun appel REST entre micro-services. On peut ajouter
un consommateur sans toucher au producteur (couplage faible). Communication **asynchrone** : le producteur
n'attend pas que les consommateurs aient traité le message.

| Terme | Sens |
|---|---|
| **Broker** | serveur Kafka qui stocke les messages |
| **Topic** | catégorie de messages, comme une table de journal (`commandes-creees`) |
| **Partition** | morceau d'un topic ; l'ordre est garanti **dans** une partition, pas entre partitions |
| **Offset** | numéro d'un message dans sa partition |
| **Clé** | choisit la partition (même clé → même partition → ordre conservé) |
| **Groupe de consommateurs** | ensemble d'instances qui se **partagent** les partitions d'un topic |
| **Offset validé (commit)** | position de lecture mémorisée par Kafka pour un groupe |

## 1.3 / 1.4 Producteur `commandes-service`

**Dépendance** : `org.springframework.kafka:spring-kafka` (version gérée par Spring Boot).

**Connexion au broker** (`application.yml`) :

```yaml
spring.kafka:
  bootstrap-servers: localhost:9092
  producer:
    key-serializer: org.apache.kafka.common.serialization.StringSerializer
    value-serializer: org.springframework.kafka.support.serializer.JsonSerializer   # objet → JSON
    acks: all                                       # le broker confirme l'écriture
    properties.spring.json.add.type.headers: false  # pas de nom de classe Java dans les en-têtes
```

**Topic** : `commandes-creees`, créé au démarrage par un bean `NewTopic` (3 partitions).

**Message JSON** : `{"commande_id":10,"client_id":2,"produit":"PC","montant":1200.0,"date":"2026-11-15"}`
(champ `date` ajouté pour la question 1.7). Classe : `record CommandeCreee` avec `@JsonProperty("commande_id")`.

**Envoi depuis l'API REST** :

```java
@PostMapping
public ResponseEntity<?> creer(@RequestBody CommandeCreee demande) {
    ...
    kafka.send("commandes-creees", String.valueOf(commande.clientId()), commande).get(10, SECONDS);
    return ResponseEntity.status(201).body(commande);
}
```

**Publier une commande** :

```bash
curl -X POST http://localhost:8080/commandes -H "Content-Type: application/json" \
     -d '{"commande_id":10,"client_id":2,"produit":"PC","montant":1200}'
```

## 1.5 Consommateur `clients-service`

```java
@KafkaListener(topics = "commandes-creees")              // group-id : clients-group (application.yml)
public void recevoir(ConsumerRecord<String, CommandeCreee> message) { ... }
```

Côté consommateur : `JsonDeserializer` avec `spring.json.value.default.type` (sa propre classe `CommandeCreee`),
enveloppé dans un `ErrorHandlingDeserializer` : un message illisible est écarté au lieu de bloquer la partition.
Le nombre de commandes par client est gardé dans une `ConcurrentHashMap`, consultable sur `GET /clients/commandes`.

Console observée :

```
[partition 2 offset 0] Commande 10 : client 2, produit PC, montant 1200.0 € — total pour le client 2 : 1 commande(s)
[partition 0 offset 0] Commande 920 : client 1, produit Souris, montant 25.0 € — total pour le client 1 : 1 commande(s)
[partition 2 offset 1] Commande 921 : client 2, produit Clavier, montant 60.0 € — total pour le client 2 : 2 commande(s)
```

Les commandes du client 2 sont toutes dans la partition 2 : c'est l'effet de la **clé**.

## 1.6 Arrêter un microservice

Expérience faite : `clients-service` arrêté, commandes 20 et 21 publiées, puis redémarrage. Au redémarrage :

```
[partition 0 offset 1] Commande 20 : client 1, produit Ecran ...
[partition 1 offset 0] Commande 21 : client 4, produit PC ...
```

- **Les événements ne sont pas perdus.** Kafka les **stocke sur disque** (durée de rétention, 7 jours par défaut),
  indépendamment de leur lecture. Le groupe `clients-group` avait validé son offset avant l'arrêt ; au redémarrage
  il reprend **juste après**, et lit les messages arrivés pendant l'absence.
- Avec REST (TP2), la même panne aurait fait échouer les appels : ici le producteur n'a rien vu.
- **Mais** le compteur du client 1 est reparti à 1 : il était **en mémoire** et a été perdu à l'arrêt. Kafka garde
  les événements, pas l'état calculé. Solutions : sauvegarder l'état en base, ou relire le topic depuis le début
  (nouveau groupe ou `kafka-consumer-groups --reset-offsets --to-earliest`).
- `auto-offset-reset: earliest` ne s'applique que si le groupe **n'a pas encore** d'offset (premier démarrage).
- Garantie par défaut : **au moins une fois** (*at-least-once*). Si le service plante après le traitement mais
  avant la validation de l'offset, le message sera relu → les traitements doivent tolérer les doublons (idempotence).

## 1.7 Deuxième consommateur `statistiques-service`

Groupe **différent** (`statistiques-group`) : il reçoit **tous** les messages, comme `clients-service`.

```bash
curl http://localhost:8082/statistiques                       # tout
curl http://localhost:8082/statistiques/produits/PC           # {"produit":"PC","commandes":2}
curl http://localhost:8082/statistiques/chiffre-affaires/2026-12   # {"mois":"2026-12","chiffreAffaires":1010.0}
```

Changement de l'événement : ajout du champ **`date`** (`"2026-11-15"`), sinon impossible de savoir à quel mois
rattacher une commande (l'heure de réception ne convient pas : un message peut être relu bien plus tard).
Ajouter un champ est une évolution **compatible** : les anciens consommateurs l'ignorent
(Jackson de Spring Kafka ne plante pas sur un champ inconnu).

## 1.8 Groupes de consommateurs

**Deux instances dans le même groupe `groupe-A`** :

```bash
java -jar clients-service/target/clients-service.jar --server.port=8083 --spring.kafka.consumer.group-id=groupe-A
java -jar clients-service/target/clients-service.jar --server.port=8084 --spring.kafka.consumer.group-id=groupe-A
```

Observé (6 commandes, clients 1 à 6) :

```
partitions assigned: [commandes-creees-0, commandes-creees-1]     ← instance 8083
partitions assigned: [commandes-creees-2]                          ← instance 8084
instance 8083 : commandes 101, 104, 105, 106
instance 8084 : commandes 102, 103
```

**Deux groupes différents** (`clients-group` et `statistiques-group`) : chacun a reçu les 6 commandes.

**Différence :**
- **Même groupe = partage de charge (file d'attente)** : chaque partition est donnée à **une seule** instance du
  groupe, chaque message n'est traité qu'**une fois** par le groupe. Si une instance s'arrête, Kafka redonne
  ses partitions aux autres (**rééquilibrage**). Au-delà de 3 instances (= nombre de partitions), les instances en trop ne reçoivent rien.
- **Groupes différents = diffusion (publish/subscribe)** : chaque groupe reçoit **tous** les messages, avec ses propres offsets.

## 1.9 Problème des philosophes avec Kafka

### Version centralisée — `philosophes-kafka/superviseur` + `philosophe`

```bash
cd code && docker compose up -d
./philosophes-kafka/lancer.sh 2
```

- Topics : `philo-demandes` (philosophe → superviseur : DEMANDE, LIBERATION, FIN ; clé = id du philosophe)
  et `philo-accords` (superviseur → philosophes : ACCORD).
- Différence avec REST : le philosophe **ne réessaie plus en boucle**. Il envoie une demande puis attend son accord.
  Le superviseur garde les demandes en attente et envoie l'accord dès qu'un voisin libère ses fourchettes.
- Le superviseur a **un seul consommateur** (`concurrency = 1`) : les messages sont traités un par un, plus
  besoin de verrou pour « vérifier puis prendre ».
- Clé = id du philosophe → ses messages DEMANDE puis LIBERATION restent dans l'ordre (même partition).
- Chaque demande a un identifiant (`demandeId`) : un philosophe ignore les accords qui ne sont pas pour sa demande en cours.

Observé : `Tous les philosophes ont terminé. Ordre dans lequel ils ont été servis : [P0, P3, P2, P4, P1, P3, P0, P2, P4, P1]`

### Version distribuée — `philosophes-kafka/distribue` (sans superviseur)

```bash
./philosophes-kafka/lancer-distribue.sh 2
```

Algorithme de **Chandy–Misra** ([`ChandyMisra.java`](code/philosophes-kafka/distribue/src/main/java/com/example/philo/distribue/ChandyMisra.java)),
les messages passent par le topic `philo-voisins` :
- chaque fourchette existe en **un seul exemplaire**, chez un des deux voisins ou en transit ;
- une fourchette est **sale** après un repas, **propre** quand on vient de la recevoir ;
- REQUETE reçue : si la fourchette est sale et qu'on ne mange pas → on la nettoie et on la donne (et on la
  redemande si on a faim) ; sinon on garde la demande et on la sert après le repas ;
- au départ, chaque fourchette est chez le voisin de plus petit numéro, sale.

**Pas d'interblocage** : la règle de départ donne un ordre de priorité sans cycle, et chaque échange le garde sans cycle.
**Pas de famine** : un philosophe qui vient de manger a des fourchettes sales, il doit les céder à un voisin affamé.
Un philosophe qui a fini reste connecté pour prêter ses fourchettes, et s'arrête quand tous ont diffusé FIN.

Observé : environ 6 à 7 messages par philosophe pour 2 repas ; jamais deux voisins à table.
Le test `ChandyMisraTest.simulationDeCinqPhilosophes` le vérifie sur 5 × 100 repas.

Une autre version distribuée (REST + horloge de Lamport) se trouve dans le projet : `PROJET/dining-philosophers`, mode `TOKEN`.

## Exécuter les micro-services et Kafka avec Docker

```bash
docker compose --profile apps up -d --build      # Kafka + Kafka UI + les 3 micro-services
curl -X POST http://localhost:8080/commandes -H "Content-Type: application/json" \
     -d '{"commande_id":500,"client_id":9,"produit":"Tablette","montant":400}'
docker compose logs clients                      # Commande 500 : client 9, produit Tablette ...
docker compose --profile apps down
```

Dans les conteneurs, les services utilisent `kafka:29092` (variable `SPRING_KAFKA_BOOTSTRAP_SERVERS`), pas `localhost`
qui désignerait le conteneur lui-même.

## REST ou Kafka ?

| | REST (TP2) | Kafka (TP3) |
|---|---|---|
| Communication | synchrone, requête/réponse | asynchrone, événements |
| Couplage | l'appelant connaît l'URL du service | le producteur ne connaît pas les consommateurs |
| Service destinataire arrêté | l'appel échoue | les messages attendent dans Kafka |
| Plusieurs destinataires | un appel par destinataire | un message, N groupes |
| Réponse immédiate | oui | non (cohérence « à terme ») |
| Quand l'utiliser | lecture, besoin d'une réponse tout de suite | notifier, découpler, absorber des pics, rejouer l'historique |
