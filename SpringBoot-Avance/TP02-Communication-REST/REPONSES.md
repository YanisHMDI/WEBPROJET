# TP2 — Communication REST entre micro-services

```
code/
├── pom.xml                       agrégateur : mvn verify construit et teste tout
├── produit-service/   :8080      catalogue des produits
├── client-service/    :8081      interroge produit-service
└── philosophes/
    ├── superviseur/   :8090      état des fourchettes (partie 2, version centralisée)
    ├── philosophe/               un philosophe = une instance (sans serveur web)
    └── lancer.sh                 lance le superviseur + 5 philosophes
```

Tests : `cd code && mvn verify` (14 tests).

## Partie 1 — produit-service et client-service

### Lancer

```bash
cd code
(cd produit-service && mvn spring-boot:run)   # terminal 1, port 8080
(cd client-service  && mvn spring-boot:run)   # terminal 2, port 8081

curl http://localhost:8080/produits/1          # {"id":1,"nom":"Ordinateur","prix":1200.0}
curl http://localhost:8081/client/produit/1    # même réponse, en passant par client-service
curl -X POST http://localhost:8080/produits -H "Content-Type: application/json" \
     -d '{"id":4,"nom":"Telephone","prix":800}'                     # 201 Created
```

### 0.1 Le micro-service produit

- **Contrôleur REST** : `ProduitController`, `@RestController` + `@RequestMapping("/produits")`.
- **Recherche par identifiant** : `@GetMapping("/{id}")` avec `@PathVariable Long id`. Renvoie
  `ResponseEntity.ok(produit)` (200) ou `ResponseEntity.notFound()` (404) si l'id n'existe pas.
- Les produits sont dans une `ConcurrentHashMap` : Tomcat traite les requêtes sur plusieurs threads.
- Le `record Produit(Long id, String nom, double prix)` est converti en JSON par **Jackson** automatiquement.

### 0.2 / 0.3 Le micro-service client et la communication

`client-service` appelle `produit-service` avec **`RestClient`** (Spring 6.1+, remplaçant moderne de `RestTemplate`) :

```java
Produit produit = produitClient.get().uri("/produits/{id}", id).retrieve().body(Produit.class);
```

L'URL de base (`http://localhost:8080`) est dans `application.properties` (`produit-service.url`) et non codée en dur.
Équivalent avec `RestTemplate` : `restTemplate.getForObject("http://localhost:8080/produits/{id}", Produit.class, id)`.

### 0.4 Questions

1. **Qui reçoit directement la requête du client ?** `client-service` (port 8081).
2. **Qui fournit réellement les informations ?** `produit-service` (port 8080).
3. **Combien de requêtes HTTP ?** **Deux** : `curl → client-service` (GET /client/produit/1) puis
   `client-service → produit-service` (GET /produits/1). Et deux réponses qui remontent.
4. **Client et serveur HTTP** : curl est client de client-service. `client-service` est **à la fois serveur**
   (pour curl) **et client** (de produit-service). `produit-service` est seulement serveur.
5. **Si produit-service est arrêté ?** La connexion est refusée : `RestClient` lève une
   `ResourceAccessException` (*Connection refused*). Sans traitement, `client-service` renverrait une
   **erreur 500** : la panne se **propage**. Ici on l'intercepte et on renvoie **503 Service Unavailable**
   `{"erreur":"produit-service indisponible"}`. Couplage fort des appels synchrones : si le service appelé
   est en panne ou lent, l'appelant l'est aussi. Solutions : Kafka (TP3, asynchrone) et Resilience4j (TP5).

Observé :

```
GET /client/produit/9  (produit inconnu)        → 404 {"erreur":"Produit 9 inconnu"}
GET /client/produit/1  (produit-service arrêté) → 503 {"erreur":"produit-service indisponible"}
```

### 0.5 Création d'un produit

`POST /produits` avec le JSON du produit → **201 Created** (400 si incomplet, 409 si l'id existe déjà).

1. **Annotation pour un POST** : `@PostMapping` (ou `@RequestMapping(method = RequestMethod.POST)`).
2. **Annotation pour lire le JSON envoyé** : `@RequestBody` (Jackson convertit le JSON en objet Java).
   À ne pas confondre avec `@PathVariable` (morceau de l'URL : `/produits/{id}`) et `@RequestParam` (`?nom=...`).
3. **GET vs POST** :

| | GET | POST |
|---|---|---|
| But | **lire** une ressource | **créer** une ressource / envoyer des données |
| Données | dans l'URL | dans le corps (ici JSON, `Content-Type: application/json`) |
| Modifie le serveur | non (**sûr**) | oui |
| Idempotent (rejouer = même effet) | oui | **non** : deux POST créent deux fois |
| Cache / favori | possible | non |
| Code de succès typique | 200 OK | 201 Created |

Les autres verbes REST : `PUT` (remplacer, idempotent), `PATCH` (modifier en partie), `DELETE` (supprimer, idempotent).

## Partie 2 — Les 5 philosophes

### Version centralisée (avec superviseur) — `code/philosophes/`

```bash
cd code/philosophes
./lancer.sh        # 3 repas par philosophe ; ./lancer.sh 1 pour un seul repas
```

- **6 micro-services** : 1 superviseur (port 8090) + 5 instances du **même** micro-service `philosophe`
  lancées avec `--philo.id=0..4` (voir TP1 : un code, plusieurs instances).
- Chaque philosophe affiche son état dans sa console : `réfléchit`, `attend ses fourchettes`, `mange`,
  puis `fin` après le nombre de repas prévu ; le micro-service s'arrête alors (`SpringApplication.exit`).
- API REST du superviseur :

| Méthode | Chemin | Effet |
|---|---|---|
| POST | `/api/fourchettes/demande?philosophe=p` | `{"accorde": true/false}` |
| POST | `/api/fourchettes/liberation?philosophe=p` | rend les fourchettes |
| POST | `/api/fin?philosophe=p` | le philosophe a terminé |
| GET | `/api/etat` | fourchettes, file d'attente, ordre servi |

- Quand les 5 ont terminé, le superviseur affiche l'ordre dans lequel ils ont été servis. Exemple observé :

```
P3 servi : fourchettes F3 et F4
P0 servi : fourchettes F0 et F1
P0 a terminé et quitte la table
P1 servi : fourchettes F1 et F2
...
Tous les philosophes ont terminé. Ordre dans lequel ils ont été servis : [P3, P0, P1, P4, P2]
```

Choix dans [`Table.java`](code/philosophes/superviseur/src/main/java/com/example/philo/superviseur/Table.java) :
- les **deux fourchettes sont données ensemble ou pas du tout** ;
- méthodes **`synchronized`** : « vérifier que c'est libre puis prendre » doit être atomique, sinon deux
  requêtes simultanées pourraient obtenir la même fourchette (condition de course) ;
- **tickets** : un philosophe qui attend reçoit un numéro ; on ne sert pas quelqu'un si un voisin attend depuis plus longtemps.
- Le test `TableTest.concurrence` lance 5 threads × 200 repas : jamais deux voisins à table, et tous finissent.

### Version distribuée (sans superviseur)

Elle est réalisée dans le projet : [`PROJET/dining-philosophers`](../../PROJET/dining-philosophers), mode `TOKEN`
(partie 3.3), expliquée dans [`docs/protocole-jetons.md`](../../PROJET/dining-philosophers/docs/protocole-jetons.md).

```bash
cd PROJET/dining-philosophers && ./scripts/run-local.sh TOKEN    # tableau de bord : http://localhost:8080
```

Principe : chaque fourchette est un **jeton unique** détenu par un des deux voisins qui la partagent.
Il n'y a plus de superviseur : un philosophe qui a faim **envoie une demande REST à ses voisins**
(`POST /api/token/request`, horodatée par une **horloge de Lamport**) ; le voisin envoie le jeton
(`POST /api/token/transfer`) s'il n'en a pas besoin ou si la demande est plus prioritaire (plus petite
date de Lamport, puis plus petit id). Un philosophe mange quand il possède ses deux jetons.

### Interblocage et famine

**Interblocage (deadlock)** : tous les processus attendent une ressource détenue par un autre, aucun n'avance.
Exemple : les 5 philosophes prennent leur fourchette gauche en même temps, puis attendent la droite pour toujours.

Les **4 conditions de Coffman**, toutes nécessaires :
1. exclusion mutuelle (une fourchette n'a qu'un détenteur) ;
2. détention et attente (on garde la gauche en attendant la droite) ;
3. pas de réquisition (on ne peut pas reprendre une fourchette à quelqu'un) ;
4. **attente circulaire** (P0 attend P1 qui attend P2 … qui attend P0).

Il suffit d'en casser **une** :
- **les deux ou rien** (notre superviseur) → casse « détention et attente » ;
- **ordre global** : prendre toujours la plus petite fourchette d'abord → casse l'attente circulaire ;
- **au plus N-1 philosophes à table** → au moins un peut manger ;
- **jetons avec priorité** (version distribuée) : le moins prioritaire rend le jeton → réquisition possible.

**Famine (starvation)** : le système avance mais **un** philosophe n'est jamais servi, parce que ses voisins
reprennent toujours les fourchettes avant lui. « Les deux ou rien » seul n'empêche pas la famine !
Remèdes : **file d'attente / tickets** (le plus ancien est servi en premier, notre superviseur),
horodatage de Lamport dans la version distribuée.

**Centralisé vs distribué :**

| | Superviseur | Distribué (jetons) |
|---|---|---|
| Simplicité | simple, état en un seul endroit | protocole plus complexe |
| Point unique de défaillance | **oui** : superviseur en panne = plus personne ne mange | non |
| Goulot d'étranglement | toutes les demandes passent par lui | communication seulement entre voisins |
| Messages par repas | 2 requêtes (demande + libération), plus les réessais | demandes + transferts de jetons entre voisins |
