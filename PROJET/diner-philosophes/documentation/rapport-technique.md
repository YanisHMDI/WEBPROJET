# Rapport technique : le dîner des philosophes en micro-services

Ce rapport présente l'architecture retenue, les protocoles conçus, les choix d'implémentation, les difficultés
rencontrées et les résultats des tests. Le code est dans ce dépôt ; [README.md](../README.md) explique comment
l'installer, le lancer et le tester.

## 1. Architecture

Trois micro-services Spring Boot 3.3 (Java 17), un module Maven chacun, comme dans les TP :

```
                            ┌─────────────────────┐
         HTTP               │ service-superviseur │  parties 2, 3.1, 3.2
   ┌───────────────────────►│                     │
   │                        └─────────────────────┘
┌──┴─────────────────┐
│ service-philosophe │◄─┐  HTTP entre philosophes : demandes, jetons et
│  P0 P1 P2 P3 P4    │──┘  libérations (3.3), maître–ouvrier (5)
└──┬──────────────┬──┘
   │              │         ┌───────────┐
   │              └────────►│ ZooKeeper │  verrous (3.4)
   │                        └───────────┘
   │  Kafka, topic philo-evenements : HUNGRY / EATING / DONE + horloge de Lamport
   ▼
┌──────────────────┐
│ service-moniteur │──► tableau de bord http://localhost:8080
└──────────────────┘
```

- **service-philosophe** : la boucle penser → avoir faim → manger (`Philosophe`). La façon d'obtenir les
  fourchettes est une interface, `Fourchettes` (`prendre()`, `rendre()`), dont l'implémentation dépend de la partie :
  la propriété `philo.mode` et `@ConditionalOnProperty` choisissent `SansFourchettes` (1), `FourchettesNaives` (2),
  `FourchettesParPaire` (3.1, 3.2), `FourchettesJetons` (3.3) ou `FourchettesZooKeeper` (3.4). La boucle tourne
  dans son propre thread ; les threads de Tomcat restent libres pour recevoir les messages des autres philosophes.
- **service-superviseur** : l'état des fourchettes pour les parties 2, 3.1 et 3.2.
- **service-moniteur** : reçoit les événements, reconstruit l'historique, détecte les conflits et les affiche.

Les durées de réflexion et de repas sont aléatoires, entre la moitié et la totalité de `philo.duree-max-ms`
(1 s par défaut).

## 2. Partie 1 : philosophes gâtés, moniteur et horloges logiques

**Horloge de Lamport** (`HorlogeLamport`) : chaque philosophe a un compteur. Il l'incrémente à chaque événement
local (`tic()`) et, à la réception d'un message, le passe à `max(local, reçu) + 1` (`recevoir()`). Chaque événement
publié porte la valeur de l'horloge : `Evenement(philosophe, type, horloge, fourchettes, mode)`.

**Transport des événements : Kafka** (TP3). Le philosophe publie dans le topic `philo-evenements` ; le moniteur le
lit avec un `@KafkaListener`. La communication est asynchrone : le philosophe ne dépend pas du moniteur, qui peut
démarrer plus tard ou redémarrer. Kafka garde les événements ; à chaque démarrage, le moniteur relit le topic depuis le
début (nouveau groupe de consommateurs, `auto-offset-reset: earliest`) et reconstruit l'historique complet.

**Reconstruction de l'historique** : le moniteur trie les événements par (horloge, identifiant du philosophe). C'est
un ordre total compatible avec la causalité : si un événement a pu en influencer un autre, il est placé avant.

**Détection des conflits** : le moniteur tient, pour chaque fourchette, le philosophe qui mange avec. Un EATING sur
une fourchette déjà tenue par un autre est un conflit, affiché en rouge sur le tableau de bord. Pour que ce contrôle ne
donne pas de faux positifs, il faut que le DONE d'un repas arrive avant l'EATING du repas suivant sur la même
fourchette. On l'obtient ainsi :
- le topic a une seule partition : le moniteur lit les événements dans l'ordre où ils ont été écrits ;
- le philosophe publie de façon synchrone (il attend l'accusé de réception de Kafka) et publie DONE **avant** de
  rendre ses fourchettes. Le repas suivant sur ces fourchettes ne peut donc être écrit qu'après ce DONE.

**Tableau de bord** : une page Thymeleaf rechargée chaque seconde : état de chaque philosophe (pense, a faim, mange),
nombre de repas, fourchettes tenues, horloge, conflits, 40 derniers événements triés par horloge. Le même état est
disponible en JSON sur `/api/etat`.

En partie 1, personne ne partage rien : les cinq philosophes mangent en même temps et aucun conflit n'est signalé.

## 3. Partie 2 : superviseur naïf

API du superviseur (`TableNaive`) :

| Requête | Effet |
|---|---|
| `GET /naif/fourchettes/{f}` | la fourchette est-elle libre ? |
| `POST /naif/fourchettes/{f}/prendre?philosophe=i` | l'attribue à `i`, sans vérifier |
| `POST /naif/fourchettes/{f}/liberer?philosophe=i` | la libère, sans vérifier qui la rend |

Le philosophe Pi demande « Fi disponible ? » jusqu'à ce que ce soit vrai, la prend, puis fait de même pour F(i+1).
Le superviseur ne fait aucun contrôle global, comme le demande le sujet.

Failles recensées par [TableNaiveTest](../service-superviseur/src/test/java/fr/cytech/projet/hamtim/superviseur/TableNaiveTest.java).
Chaque test réussit quand la faille est présente :

| Test | Faille |
|---|---|
| `faille1_interblocage` | chacun a pris sa fourchette gauche : plus personne ne peut obtenir sa droite, le dîner est bloqué |
| `faille2_doubleAttribution` | entre « disponible ? » et « prendre », un autre a pris la fourchette ; le superviseur l'attribue une seconde fois |
| `faille3_liberationParUnAutre` | n'importe qui peut libérer une fourchette qu'il ne tient pas |
| `faille4_famine` | sans file d'attente, le plus rapide gagne toujours ; un philosophe peut attendre sans fin |
| `faille5_concurrenceSansVerrou` | quatre threads demandent F1 au même instant (barrière) : tous l'obtiennent, l'état partagé n'est pas protégé |

En exécution réelle (45 s), ces situations sont rares, car les durées aléatoires désynchronisent les philosophes ; les
tests les provoquent de façon déterministe.

## 4. Parties 3.1 et 3.2 : les deux fourchettes en une seule demande

`POST /paire/demande?philosophe=i` demande Fi et F(i+1) ensemble ; la réponse est `{"accorde": true|false}`. Le
superviseur vérifie que les deux sont libres, puis les réserve toutes les deux. Un philosophe refusé réessaie 50 ms
plus tard. Prendre les deux fourchettes d'un coup supprime l'interblocage, puisque personne ne garde une fourchette en
attendant l'autre.

- **3.1, sans verrou** (`TablePaires`) : Tomcat traite les requêtes sur plusieurs threads. Deux threads peuvent
  vérifier en même temps qu'une fourchette est libre, puis la réserver tous les deux (vérifier puis agir, sans
  atomicité). Une pause réglable entre la vérification et la réservation (`superviseur.fenetre-ms`, 5 ms dans
  les scripts) élargit cette fenêtre pour rendre le défaut observable.
- **3.2, avec verrou** (`TablePairesVerrou`) : un `ReentrantLock` entoure la section critique (vérifier et réserver,
  libérer, lire l'état). Elle s'exécute alors en entier, un thread à la fois.

Résultats :
- `TablePairesTest` : cinq threads font chacun 100 repas. Sans verrou, deux voisins mangent ensemble. Avec verrou,
  jamais, et ce test est répété 3 fois.
- En exécution réelle (5 philosophes, 45 s) : **1 conflit sans verrou** (F2 utilisée par P1 et P2), **0 avec verrou**.

Limite : le superviseur ne garantit pas l'équité, car un philosophe peut être refusé indéfiniment par ses voisins. Il
est aussi un point unique de défaillance, ce qui motive la partie 3.3.

## 5. Partie 3.3 : protocole distribué par jetons

### 5.1 Règle d'attribution

Pi gère Fi : il détient son jeton au départ. Quand il a faim, il demande **Fi et une autre fourchette tirée au
hasard** parmi les N − 1 autres (`Fourchettes.tirer`) : deux fourchettes quelconques, sans contrainte de voisinage.
Fi garantit que chaque philosophe demande toujours une fourchette qu'il gère ; le tirage répartit la charge.

### 5.2 Messages (HTTP)

| Message | Contenu | Envoyé |
|---|---|---|
| `POST /jetons/demande` | philosophe, horloge de Lamport, deux fourchettes | à tous les autres, quand Pi a faim |
| `POST /jetons/jeton` | fourchette, version, expéditeur, horloge | à un seul philosophe |
| `POST /jetons/liberation` | philosophe, horloge de la demande servie | à tous les autres, après le repas |

### 5.3 Le protocole

Chaque philosophe connaît ses jetons, sa demande en cours et une **file** de toutes les demandes reçues, triée par
(horloge de Lamport, identifiant) : le même ordre total chez tout le monde.

1. **Avoir faim** : Pi date sa demande, la range dans sa file et la diffuse.
2. **Recevoir une demande** : la ranger dans la file (mémorisation des demandes horodatées).
3. **Servir** : après chaque changement, pour chaque jeton que Pi détient et n'utilise pas pour manger, Pi cherche
   **la demande la plus ancienne qui a besoin de cette fourchette**. Si ce n'est pas la sienne, il envoie le jeton.
4. **Manger** dès que l'on détient les deux jetons de sa demande. Après le repas : retirer sa demande, diffuser la
   libération (chacun la retire de sa file), puis appliquer la règle 3 : les jetons partent vers les demandes en
   attente.

Les méthodes de `ProtocoleJetons` sont `synchronized` : les messages arrivent en parallèle sur les threads de Tomcat,
et l'état local est modifié en section critique. Le thread du philosophe attend ses jetons avec `wait()` ;
l'arrivée d'un jeton le réveille avec `notifyAll()`.

### 5.4 Propriétés

- **Sûreté** : un jeton n'existe qu'en un exemplaire. Il est retiré de l'expéditeur avant d'être envoyé, et un
  philosophe ne mange qu'avec les deux jetons de sa demande. Une fourchette ne peut donc pas servir à deux philosophes à
  la fois.
- **Pas d'interblocage** : tous classent les demandes dans le même ordre. La demande en attente la plus ancienne
  reçoit chacun de ses deux jetons : son détenteur le lui donne dès qu'il ne mange pas avec, et elle ne le cède à
  personne, puisqu'aucune demande plus ancienne n'attend. Il n'y a pas d'attente circulaire.
- **Pas de famine, et équité** : une demande D ne passe qu'après les demandes plus anciennes. Grâce aux horloges de
  Lamport, toute demande émise après avoir reçu D est datée après D ; seul un nombre fini de demandes peut donc
  passer avant D. Il s'agit de « premier arrivé, premier servi » au sens de l'horloge logique.

### 5.5 Concurrence, délais et retransmissions

- Les messages sont envoyés en arrière-plan. Le philosophe n'attend pas la réponse, et un pair lent ne bloque
  personne.
- **Retransmission** (Resilience4j, TP5) : un message qui échoue (pair injoignable, délai dépassé) est renvoyé
  jusqu'à 30 fois, à 1 s d'intervalle. Une réponse 4xx (message invalide) n'est pas renvoyée.
- Un message peut donc arriver **en double, en retard ou dans le désordre**. Le protocole le tolère :
  - chaque jeton porte un **numéro de version**, incrémenté à chaque transfert ; un jeton déjà vu est ignoré, ce qui
    empêche qu'un doublon crée un second jeton ;
  - une demande dont la libération est déjà arrivée est ignorée (`liberees[]`), de même qu'une demande remplacée
    par une plus récente du même philosophe.
- Injection de pannes : `philo.reseau.delai-max-ms` ajoute un retard aléatoire avant chaque message.

Coût d'un repas : N − 1 demandes et N − 1 libérations diffusées, plus les transferts de jetons. Sans concurrence, il
y en a 2 ; il y en a davantage quand un jeton reçu est cédé à une demande plus ancienne arrivée entre-temps. Mesuré
avec 5 philosophes pendant 45 s : 985 messages pour 88 repas, soit **11,2 messages par repas** (8 diffusés et
3,2 jetons en moyenne). Le coût croît linéairement avec N.

### 5.6 Traces d'exécution

[JetonsIntegrationTest](../service-philosophe/src/test/java/fr/cytech/projet/hamtim/philosophe/jetons/JetonsIntegrationTest.java)
démarre cinq applications Spring Boot (vrais échanges HTTP, Kafka embarqué) avec des repas courts (20 ms au plus), les
fait commencer au même instant, puis relit la trace dans Kafka et l'analyse :
- **conflits** : une fourchette utilisée par deux philosophes à la fois ;
- **cohérence de Lamport** : l'horloge d'un philosophe ne recule jamais, et un repas sur une fourchette est daté
  après le DONE du repas précédent sur cette fourchette ;
- **vivacité et équité** : nombre de repas de chacun, équité = repas du moins servi / repas du plus servi.

| Scénario | Événements | Repas par philosophe | Équité | Conflits | Incohérences de Lamport |
|---|---|---|---|---|---|
| tous affamés en même temps (6 s) | 1171 | 77, 78, 77, 78, 79 | 0,97 | 0 | 0 |
| messages retardés de 0 à 30 ms, donc désordonnés (6 s) | 402 | 26, 27, 26, 27, 26 | 0,96 | 0 | 0 |
| P4 injoignable pendant 2 s, puis de retour | 945 | 64, 65, 61, 63, 60 | 0,92 | 0 | 0 |

Dans le dernier scénario, les messages destinés à P4 sont retransmis jusqu'à son arrivée, sans conflit, et chacun
continue de manger. Ces chiffres viennent d'une exécution et varient un peu d'une exécution à l'autre : sur les
nôtres, l'équité est restée entre 0,87 et 0,97, toujours sans conflit ni incohérence.

## 6. Partie 3.4 : verrous ZooKeeper et comparaison

`FourchettesZooKeeper` utilise la recette « lock » d'Apache Curator : un verrou par fourchette
(`/philosophes/fourchettes/F<f>`). Les deux verrous d'un repas sont pris ensemble avec `InterProcessMultiLock`. La
règle d'attribution est la même qu'en 3.3 (Fi + une fourchette au hasard), pour comparer à conditions égales.

- **Pas d'interblocage** : les verrous sont toujours pris dans l'ordre croissant des numéros de fourchette. Il n'y a
  donc pas d'attente circulaire.
- **Équité** : un verrou Curator est une file de nœuds séquentiels, servie dans l'ordre d'arrivée.
- **Panne** : ces nœuds sont éphémères. Si un philosophe tombe, sa session ZooKeeper expire et ses verrous sont
  libérés.

Tests ([FourchettesZooKeeperTest](../service-philosophe/src/test/java/fr/cytech/projet/hamtim/philosophe/zookeeper/FourchettesZooKeeperTest.java),
serveur ZooKeeper de test) : exclusion mutuelle et absence d'interblocage avec des philosophes concurrents ; un client
arrêté libère ses verrous et les autres continuent de manger. En exécution réelle (45 s), on observe 0 conflit.

**Comparaison** (mêmes conditions : 5 philosophes, même règle d'attribution, 45 s, durées aléatoires de 0,5 à 1 s) :

| Critère | Protocole à jetons (3.3) | Verrous ZooKeeper (3.4) |
|---|---|---|
| Code à écrire | environ 420 lignes : protocole, messages, envoi, retransmission | environ 90 lignes |
| Infrastructure | aucune, les philosophes seuls | un serveur ZooKeeper (trois en production) |
| Messages par repas | 11,2 mesurés pour N = 5, croît avec N (diffusion) | quelques requêtes à ZooKeeper par verrou (créer un nœud, lire la file, supprimer le nœud), indépendant de N |
| Repas en 45 s | 88 (17 à 19 chacun) | 82 (14 à 19 chacun) |
| Équité | ordre global des horloges de Lamport | une file d'attente par fourchette, premier arrivé, premier servi |
| Interblocage | évité par l'ordre total des demandes | évité par l'ordre de prise des verrous |
| Panne définitive d'un philosophe | ses jetons sont perdus : ses fourchettes restent bloquées | sa session expire, ses verrous sont libérés |
| Point central | aucun | ZooKeeper (répliqué en production, consensus ZAB) |
| Correction | à démontrer et à tester nous-mêmes | recette éprouvée |

Les deux solutions ont un débit comparable ici, car les repas sont longs devant le coût des messages. ZooKeeper
demande beaucoup moins de code et tolère la panne d'un philosophe ; il ajoute en contrepartie un service à déployer et
à répliquer, et chaque prise de verrou passe par lui. Le protocole à jetons n'a pas de point central, mais tout ce
que ZooKeeper offre (ordre, files d'attente, détection des pannes) doit y être conçu, prouvé et testé à la main ; il
ne gère pas la panne définitive d'un philosophe.

## 7. Partie 4 : stratégie de test et résultats

`mvn verify` lance **55 tests, tous réussis**. La CI les relance à chaque push.

| Niveau | Outils | Tests |
|---|---|---|
| Unitaires | JUnit 5, Mockito, AssertJ | horloge de Lamport ; boucle du philosophe : ordre HUNGRY → prendre → EATING → DONE → rendre, et une erreur n'arrête pas la boucle ; appels au superviseur (Mockito) ; protocole à jetons : diffusion horodatée, ordre de la file, transfert, jeton gardé pendant le repas, doublons, demandes périmées, messages invalides refusés ; tables du superviseur ; moniteur ; graphe |
| Intégration | `@WebMvcTest`, `@SpringBootTest`, `@EmbeddedKafka`, `TestingServer` (Curator) | API REST du superviseur ; moniteur alimenté par Kafka ; 5 philosophes en HTTP réel (diffusion des demandes, transfert des jetons, coordination) ; ZooKeeper ; maître et ouvriers en HTTP réel |
| Concurrence | threads, `CyclicBarrier`, `@RepeatedTest` | superviseur sans / avec verrou (5 threads × 100 repas) ; 5 philosophes × 200 repas sur un réseau simulé qui livre les messages dans le désordre ; demandes simultanées sur 5 applications |
| Résilience | retards et pannes injectés | messages retardés de 0 à 30 ms ; philosophe injoignable puis de retour ; philosophe arrêté pendant qu'il tient des verrous ZooKeeper ; ouvrier absent ou trop lent (partie 5) |

Exécutions réelles avec [lancer.sh](../lancer.sh) : 5 philosophes, 45 s par partie, durées aléatoires de 0,5 à 1 s,
conflits comptés par le moniteur.

| Partie | Repas par philosophe | Conflits |
|---|---|---|
| 1, philosophes gâtés | 27 à 29 | 0 (aucune fourchette partagée) |
| 2, superviseur naïf | 15 à 16 | 0 (les failles sont montrées par les tests) |
| 3.1, sans verrou | 16 à 18 | **1** |
| 3.2, avec verrou | 15 à 16 | 0 |
| 3.3, jetons | 17 à 19 | 0 |
| 3.4, ZooKeeper | 14 à 19 | 0 |

### Ce que les tests vérifient, et ce qu'ils ne vérifient pas

Les tests observent **des exécutions particulières**. Ils montrent qu'une propriété a tenu sur ces exécutions, pas
qu'elle tient sur toutes :
- **Sûreté** (jamais deux philosophes sur une fourchette) : vérifiée sur des milliers de repas, avec des
  entrelacements variés. On ne peut pas énumérer tous les entrelacements de cinq processus et d'un réseau
  asynchrone. Une preuve demande un modèle formel du protocole (TLA+, Promela/SPIN) et un model-checker qui explore
  tous les états, au moins pour N petit.
- **Absence d'interblocage et de famine** : ce sont des propriétés de vivacité, qui portent sur des exécutions
  infinies (« finira par manger »). Un test de durée finie ne peut vérifier qu'une approximation : chacun a mangé au
  moins 5 fois, l'équité dépasse 0,5. Le raisonnement de la section 5.4 donne l'argument ; une preuve formelle
  utiliserait la logique temporelle et des hypothèses d'équité sur l'ordonnancement et le réseau.
- **Tolérance aux pannes** : on a testé des retards, des indisponibilités temporaires et des doublons. Il n'y a pas de
  partition réseau durable, de perte définitive de message (au-delà de 30 essais), ni de panne définitive d'un
  philosophe qui détient un jeton : dans ce dernier cas, le protocole 3.3 bloque les fourchettes concernées, alors que
  ZooKeeper les libère.
- Les tests de concurrence dépendent de l'ordonnancement. Ils sont répétés (`@RepeatedTest`), et la fenêtre de
  concurrence est élargie pour que le défaut de la partie 3.1 apparaisse à coup sûr.

## 8. Partie 5 : architecture maître–ouvrier sur un grand graphe

N'importe quel philosophe peut jouer le maître (`POST /maitre/...`) ; les autres philosophes sont ses ouvriers
(`/ouvrier/...`). C'est l'architecture Master–Worker du sujet. Le graphe est généré à partir d'une graine (n nœuds,
m arcs, sans boucle), et chaque résultat est comparé au calcul séquentiel (`correct`).

### 8.1 Degré de chaque nœud

- **Partitionnement** : les nœuds sont coupés en k intervalles contigus, un par ouvrier (0 … n/k − 1, etc.).
- **Données transmises** : chaque ouvrier reçoit son intervalle [début, fin[ et **les arcs qui touchent un de ses
  nœuds** (`TacheDegres`). Un arc entre deux partitions est envoyé aux deux.
- **Calcul** : un ouvrier ne compte que les extrémités qui appartiennent à son intervalle. Il renvoie le tableau des
  degrés de ses nœuds ; le maître le recopie à sa place.
- **Pas de double comptage** : un arc (u, v) entre deux partitions est vu par les deux ouvriers, mais chacun ne
  compte que son extrémité : u chez l'un, v chez l'autre. Chaque extrémité est donc comptée une fois, par le seul
  ouvrier propriétaire du nœud. Les intervalles sont disjoints et le maître ne garde qu'un résultat par intervalle.

### 8.2 Ouvrier indisponible ou en retard

Chaque appel a un délai maximal (`philo.graphe.attente-max-ms`). Si un ouvrier ne répond pas à temps ou renvoie une
erreur, **sa tâche est relancée** sur l'ouvrier suivant ; si aucun ne répond, le maître la calcule lui-même. Le
résultat final reste correct pour deux raisons :
- une tâche ne dépend que de ses données : la relancer donne le même résultat (idempotence) ;
- le maître ne garde qu'un résultat par tâche, et la réponse tardive d'un ouvrier abandonné n'est jamais lue, car la
  connexion est coupée au délai. Elle ne peut donc pas être comptée deux fois.

[MaitreOuvrierTest](../service-philosophe/src/test/java/fr/cytech/projet/hamtim/philosophe/graphe/MaitreOuvrierTest.java)
le vérifie avec un ouvrier absent et un ouvrier qui répond en 3 s pour un délai de 1 s : résultat correct, tâches
relancées.

### 8.3 Accessibilité

Trouver si t est accessible depuis s : parcours en largeur, **niveau par niveau**.
- Le maître envoie une fois à chaque ouvrier les **arcs sortants** de ses nœuds ; l'ouvrier les garde sous le
  numéro du calcul et de la partition.
- À chaque niveau, le maître découpe la frontière selon le propriétaire de chaque nœud et demande en parallèle à
  chaque ouvrier les successeurs des nœuds qui sont chez lui. Il marque les nouveaux nœuds visités, qui forment la
  frontière suivante.
- On s'arrête quand t est atteint ou que la frontière est vide.
- Pannes : si un ouvrier ne répond pas à l'envoi de sa partition, elle est confiée à l'ouvrier suivant. S'il tombe
  pendant le parcours, le maître, qui en a gardé une copie, la traite lui-même jusqu'à la fin. Le résultat reste
  exact : la réponse d'un ouvrier abandonné n'est jamais lue, et le maître recalcule les mêmes successeurs.

### 8.4 Performances

Mesures obtenues avec [mesurer-graphe.sh](../mesurer-graphe.sh) : P0 joue le maître, les autres philosophes sont ses
ouvriers, et tout tourne sur la même machine (macOS arm64, 8 cœurs). Chaque point est une mesure unique, après un
échauffement de la JVM. Le temps séquentiel est celui du même calcul fait par le maître seul, en mémoire.

| Calcul | Nœuds | Arcs | Ouvriers | Distribué (ms) | Séquentiel (ms) | Correct |
|---|---|---|---|---|---|---|
| degrés | 100 000 | 500 000 | 1 | 66 | 1 | oui |
| degrés | 100 000 | 500 000 | 2 | 65 | 1 | oui |
| degrés | 100 000 | 500 000 | 4 | 82 | 1 | oui |
| degrés | 1 000 000 | 5 000 000 | 1 | 567 | 12 | oui |
| degrés | 1 000 000 | 5 000 000 | 2 | 542 | 14 | oui |
| degrés | 1 000 000 | 5 000 000 | 4 | 967 | 15 | oui |
| accessibilité | 1 000 000 | 2 000 000 | 1 | 850 | 52 | oui |
| accessibilité | 1 000 000 | 2 000 000 | 2 | 506 | 40 | oui |
| accessibilité | 1 000 000 | 2 000 000 | 4 | 662 | 44 | oui |

Analyse :
- **Le calcul distribué est beaucoup plus lent que le calcul séquentiel** : 40 à 65 fois pour les degrés et 13 à
  16 fois pour l'accessibilité, sur 1 million de nœuds. Calculer les degrés coûte une opération par arc : 12 ms pour
  5 millions d'arcs. Le temps distribué est presque entièrement de la communication : découpage par le maître,
  conversion des arcs en JSON (plusieurs dizaines de Mo), transfert HTTP, relecture chez l'ouvrier. C'est la loi
  d'Amdahl : la partie séquentielle (préparer et transmettre les données) domine, et paralléliser le reste ne
  rapporte presque rien.
- **Ajouter des ouvriers n'aide pas, et peut nuire.** Pour les degrés, un arc entre deux partitions est envoyé deux
  fois. Sur un graphe aléatoire, c'est le cas d'une proportion 1 − 1/k des arcs : avec 4 ouvriers, il faut
  transmettre environ 1,75 fois plus de données qu'avec 1 (967 ms contre 567 ms). De plus, les ouvriers partagent ici
  les mêmes 8 cœurs : ils n'apportent pas de puissance de calcul supplémentaire.
- **Accessibilité** : passer de 1 à 2 ouvriers accélère l'envoi des partitions, fait en parallèle (850 ms puis
  506 ms). Avec 4 ouvriers, chaque niveau du parcours demande plus d'allers-retours, et la synchronisation niveau par
  niveau (un aller-retour par niveau et par ouvrier) l'emporte (662 ms).
- **Quand la distribution est-elle utile ?** Quand le calcul par nœud est coûteux par rapport au volume de données à
  transférer, quand le graphe ne tient pas dans la mémoire d'une seule machine, ou quand les données sont déjà
  réparties sur les ouvriers et qu'on ne transfère que les résultats. Dans ces cas, le partitionnement et la relance
  des tâches décrits plus haut restent valables.

## 9. Partie 6 : DevOps

| Besoin | Mise en œuvre |
|---|---|
| Conteneurisation | `Dockerfile` générique en deux étapes, comme au TP3 : Maven construit le jar, l'image finale ne contient que le JRE. `docker-compose.yml` lance Kafka (KRaft), ZooKeeper, le moniteur, le superviseur et 5 philosophes ; `MODE` choisit la partie |
| Communication asynchrone | Kafka : événements des philosophes vers le moniteur |
| Orchestration | Kubernetes, dossier `kubernetes/` (Kustomize). Les philosophes forment un **StatefulSet** : chaque pod garde son nom (`philosophe-0` … `philosophe-4`), son numéro devient `PHILO_ID`, et un service *headless* lui donne une adresse DNS stable (`philosophe-2.philosophe`). La partie jouée est dans un ConfigMap (`kubernetes/choix-de-la-partie.yaml`) |
| CI/CD (GitHub Actions) | à chaque push ou pull request : `mvn verify` et rapports de test ; construction des 3 images, déploiement sur un cluster Kubernetes de test (kind), vérification que le dîner tourne sans conflit |
| Supervision | tableau de bord du moniteur (états, conflits, historique) ; Actuator `/actuator/health`, utilisé par les sondes de Kubernetes |
| Journalisation | journaux sur la sortie standard, horodatés à la milliseconde : `logs/` avec `lancer.sh`, `docker compose logs`, `kubectl logs` ; chaque philosophe trace ses états, et le moniteur trace les conflits |
| Gestion des pannes | `restart: on-failure` (Compose) ; sondes Kubernetes *startup*, *liveness* (redémarrage d'un service bloqué) et *readiness* ; retransmission des messages (Resilience4j) ; événements conservés par Kafka et relus par le moniteur ; verrous éphémères (ZooKeeper) ; relance des tâches (maître–ouvrier) |

## 10. Difficultés rencontrées et solutions

| Difficulté | Solution |
|---|---|
| Le moniteur signalait des conflits qui n'existaient pas : l'EATING d'un philosophe arrivait avant le DONE du précédent | publication synchrone, une seule partition, DONE publié avant de rendre les fourchettes (section 2) |
| Avec les retransmissions, un jeton pouvait arriver deux fois et exister en double | numéro de version sur chaque jeton ; une version déjà vue est ignorée |
| Une demande retardée pouvait arriver après sa libération et rester dans la file pour toujours, ce qui bloquait le jeton | mémoriser la dernière demande libérée de chaque philosophe et ignorer les demandes plus anciennes |
| Partie 5 : un ouvrier qui remplace un ouvrier en panne peut recevoir deux partitions du même calcul, et la seconde écrasait la première | partitions rangées par (calcul, numéro de partition) |
| Le défaut de la partie 3.1 est trop rare pour être vu à coup sûr | pause réglable entre « vérifier » et « réserver » (`superviseur.fenetre-ms`) |
| Un verrou Curator doit être rendu par le thread qui l'a pris | `prendre()` et `rendre()` sont appelés par le thread du philosophe |
| Tester 5 philosophes ensemble sans Docker | 5 contextes Spring Boot dans la même JVM (`SpringApplicationBuilder`, ports distincts) et Kafka embarqué |
| Docker Compose construisait en parallèle la même image pour les 5 philosophes, et les constructions entraient en conflit | seul `philosophe-0` construit l'image, les quatre autres la réutilisent |
| Risque sur une machine lente (2 cœurs dans la CI) : 7 JVM qui démarrent ensemble peuvent dépasser le délai de la sonde *liveness*, et Kubernetes les redémarrerait en boucle | sonde *startup* : 3 min pour démarrer avant que les autres sondes ne s'appliquent |

## 11. Limites

- Le nombre de philosophes et leurs adresses sont fixés à l'avance ; il n'y a pas d'arrivée ni de départ en cours de
  route.
- Protocole à jetons : un philosophe qui tombe définitivement en détenant un jeton bloque cette fourchette, car
  aucun mécanisme ne régénère le jeton. C'est la principale différence avec ZooKeeper.
- Le superviseur garde l'état des fourchettes en mémoire : c'est un point unique de défaillance.
- Kafka et ZooKeeper ont un seul nœud ; un vrai déploiement en aurait au moins trois.
