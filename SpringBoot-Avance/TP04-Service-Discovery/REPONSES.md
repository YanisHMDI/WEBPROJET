# TP4 — Enregistrement et découverte de services (Eureka)

Reproduction du guide <https://spring.io/guides/gs/service-registration-and-discovery>, avec Spring Cloud 2023.0.3
(compatible Spring Boot 3.3).

```
code/
├── eurekaserver/  :8761   l'annuaire (@EnableEurekaServer) + tableau de bord web
├── servicea/      :8081   s'inscrit sous le nom "servicea", répond sur /helloWorld
├── serviceb/      :8082   cherche "servicea" dans l'annuaire puis l'appelle
└── lancer.sh              Eureka + 2 instances de servicea (8081, 8083) + serviceb
```

Tests : `cd code && mvn verify`.

## Lancer

```bash
cd code
./lancer.sh
```

- Tableau de bord Eureka : <http://localhost:8761> (liste des services inscrits et de leurs instances)
- <http://localhost:8082/helloEureka> : version du guide (première instance trouvée)
- <http://localhost:8082/helloEureka/lb> : version avec répartition de charge
- <http://localhost:8082/annuaire> : ce que serviceb voit dans l'annuaire

Ou à la main, dans l'ordre : `eurekaserver`, puis `servicea`, puis `serviceb` (`mvn spring-boot:run` dans chaque dossier).
Une deuxième instance de servicea : `PORT=8083 mvn spring-boot:run`.

## Le problème résolu

Dans le TP2, `client-service` appelait `http://localhost:8080` : **adresse écrite en dur**. Ça ne marche plus quand :
- le service a **plusieurs instances** (laquelle appeler ?) ;
- les instances **changent d'adresse** (conteneurs, cloud, redémarrages) ;
- une instance **tombe en panne** (il ne faut plus l'appeler).

**Solution : un annuaire (service registry).** Chaque instance s'y inscrit au démarrage avec son nom et son adresse ;
les clients y cherchent un service **par son nom**.

```
       ① s'inscrit "servicea → 10.0.0.5:8081"      ┌──────────────┐
 servicea:8081 ───────────────────────────────────▶│              │
 servicea:8083 ───────────────────────────────────▶│  Eureka      │
       (② battement de cœur toutes les 30 s)        │  :8761       │
                                                    │              │
 serviceb ──── ③ « où est servicea ? » ───────────▶│              │
          ◀─── [10.0.0.5:8081, 10.0.0.5:8083] ─────└──────────────┘
          ──── ④ GET http://10.0.0.5:8083/helloWorld ──▶ servicea:8083
```

## Le code

**Serveur Eureka** : dépendance `spring-cloud-starter-netflix-eureka-server` + `@EnableEurekaServer`.

```properties
server.port=8761
eureka.client.register-with-eureka=false   # le serveur ne s'inscrit pas chez lui-même
eureka.client.fetch-registry=false
```

**Client (servicea, serviceb)** : dépendance `spring-cloud-starter-netflix-eureka-client`. Rien à coder : au démarrage
le service s'inscrit automatiquement.

```properties
spring.application.name=servicea                               # nom dans l'annuaire
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
```

**Découverte avec `DiscoveryClient`** (version du guide) :

```java
ServiceInstance instance = discoveryClient.getInstances("servicea").get(0);
String reponse = restClient.get().uri(instance.getUri() + "/helloWorld").retrieve().body(String.class);
```

**Découverte + répartition de charge avec `@LoadBalanced`** :

```java
@Bean @LoadBalanced
RestClient.Builder loadBalancedRestClientBuilder() { return RestClient.builder(); }

loadBalancedClient.get().uri("http://servicea/helloWorld")...   // "servicea" = nom, pas une machine
```

Spring Cloud LoadBalancer remplace `servicea` par l'adresse d'une instance, **à tour de rôle** (round-robin).

**`@EnableDiscoveryClient`** n'est plus nécessaire : la présence du starter suffit.

## Observations

Annuaire vu par serviceb : `servicea → :8083`, `servicea → :8081`, `serviceb → :8082`.

Répartition de charge (`/helloEureka/lb`, 4 appels) :

```
Hello world from Service A (port 8083)!
Hello world from Service A (port 8081)!
Hello world from Service A (port 8083)!
Hello world from Service A (port 8081)!
```

Après l'arrêt de l'instance 8081 (environ 40 s plus tard) : toutes les réponses viennent de 8083.
Arrêt propre → l'instance se **désinscrit**. Arrêt brutal (crash) → Eureka l'enlève quand il ne reçoit plus
ses battements de cœur (90 s par défaut). Pendant ce délai, un client peut encore l'appeler : c'est pour ça
qu'on combine la découverte avec des **réessais** et un **disjoncteur** (TP5).

## Questions de compréhension

**Pourquoi le délai avant de voir un changement ?** Plusieurs caches : chaque client garde une copie de
l'annuaire (rafraîchie toutes les 30 s, ici 5 s pour serviceb), et LoadBalancer garde sa propre liste (35 s).
Eureka privilégie la **disponibilité** à la cohérence immédiate (théorème CAP : AP).

**Que se passe-t-il si Eureka s'arrête ?** Les clients gardent leur dernière copie de l'annuaire : les appels
continuent de fonctionner, mais les nouvelles instances ne sont plus connues. En production on lance plusieurs
serveurs Eureka qui se répliquent.

**Mode auto-préservation** (bandeau rouge « EMERGENCY! ») : si trop d'instances arrêtent d'envoyer leurs battements
en même temps, Eureka suppose un problème réseau et **n'efface plus personne**, plutôt que de vider l'annuaire à tort.

**Découverte côté client ou côté serveur ?**
- **Côté client** (Eureka + LoadBalancer) : le client interroge l'annuaire et choisit lui-même l'instance.
- **Côté serveur** (Kubernetes Service, répartiteur de charge, API Gateway) : le client appelle une adresse fixe
  et l'infrastructure choisit l'instance. Dans Kubernetes on n'utilise généralement pas Eureka : le DNS
  `http://servicea` le fait déjà.

**Autres annuaires** : Consul, ZooKeeper (vu dans le projet, partie 3.4), etcd, DNS de Kubernetes.
