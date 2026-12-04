# Fiche de révision — Spring Boot, micro-services et systèmes distribués

Tout ce qui a été vu dans les TP Spring Boot (1 à 5), les TP Spring Boot avancé (1 à 5) et le projet
« dîner des philosophes ». Chaque partie renvoie au TP où la notion est mise en pratique.

## Sommaire

1. [Spring Boot : les bases](#1-spring-boot--les-bases) — TP1 à TP4
2. [Spring MVC et Thymeleaf](#2-spring-mvc-et-thymeleaf) — TP1 à TP5
3. [Spring Data JPA](#3-spring-data-jpa) — TP5
4. [HTTP et API REST](#4-http-et-api-rest) — Avancé TP2
5. [Micro-services, instances et ports](#5-micro-services-instances-et-ports) — Avancé TP1
6. [Docker](#6-docker) — Avancé TP1, TP3, projet
7. [Kafka et la communication par événements](#7-kafka-et-la-communication-par-événements) — Avancé TP3
8. [Découverte de services (Eureka)](#8-découverte-de-services-eureka) — Avancé TP4
9. [Résilience (Resilience4j)](#9-résilience-resilience4j) — Avancé TP5
10. [Concurrence : section critique et verrous](#10-concurrence--section-critique-et-verrous) — projet, Avancé TP2
11. [Interblocage et famine — les philosophes](#11-interblocage-et-famine--les-philosophes) — projet, Avancé TP2 et TP3
12. [Systèmes distribués : temps, jetons, coordination](#12-systèmes-distribués--temps-jetons-coordination) — projet
13. [Master–Worker et calcul parallèle](#13-masterworker-et-calcul-parallèle) — projet partie 5
14. [DevOps : Kubernetes, CI/CD, supervision](#14-devops--kubernetes-cicd-supervision) — projet partie 6
15. [Tests](#15-tests) — tous les TP
16. [Pièges fréquents](#16-pièges-fréquents)
17. [Questions types et réponses courtes](#17-questions-types-et-réponses-courtes)
18. [Aide-mémoire des commandes](#18-aide-mémoire-des-commandes)

---

## 1. Spring Boot : les bases

### Spring et Spring Boot

- **Spring** : framework Java dont le cœur est un **conteneur** qui crée les objets de l'application (les **beans**)
  et les relie entre eux (**injection de dépendances**).
- **Spring Boot** : Spring « prêt à l'emploi ».
  - **Starters** : une dépendance qui en tire tout un ensemble (`spring-boot-starter-web` = Spring MVC + Tomcat + Jackson).
  - **Auto-configuration** : Boot configure ce qu'il trouve dans le classpath (Tomcat sur 8080, une `DataSource` si H2 est présent…).
  - **Serveur embarqué** : l'application est un simple `jar` qu'on lance avec `java -jar`, pas de serveur à installer.
  - **Configuration externe** : `application.properties` / `application.yml`, variables d'environnement, arguments.

### `@SpringBootApplication`

```java
@SpringBootApplication
public class Tp1Application {
    public static void main(String[] args) {
        SpringApplication.run(Tp1Application.class, args);   // démarre le conteneur et Tomcat, puis rend la main
    }
}
```

Elle regroupe trois annotations :

| Annotation | Rôle |
|---|---|
| `@Configuration` | la classe peut déclarer des beans avec `@Bean` |
| `@EnableAutoConfiguration` | active l'auto-configuration |
| `@ComponentScan` | cherche les composants dans **son package et ses sous-packages** |

> Piège : un contrôleur placé hors du package de la classe principale (ex. `com.example.web` alors que
> l'application est dans `com.example.demo`) n'est **pas trouvé** → 404.

### Inversion de contrôle et injection de dépendances

On ne fait pas `new ContactRepository()` : on **déclare** ce dont on a besoin et Spring le fournit.

```java
@Controller
public class Ctr {
    private final ContactRepository repo;
    public Ctr(ContactRepository repo) { this.repo = repo; }   // injection par constructeur (recommandée)
}
```

| Façon d'injecter | Remarque |
|---|---|
| Par constructeur | recommandée : champs `final`, facile à tester, dépendances visibles |
| `@Autowired` sur un champ | courte, mais difficile à tester sans Spring |
| Par setter | pour les dépendances facultatives |

- Un seul constructeur → `@Autowired` est inutile. **Plusieurs constructeurs → il faut `@Autowired` sur celui à utiliser**
  (sinon : *No default constructor found*, vu au TP3 avancé).
- Plusieurs beans du même type → `@Qualifier("nom")` ou `@Primary` (vu au TP4 avancé).
- Par défaut un bean est un **singleton** : une seule instance partagée par tous les threads → pas d'état modifiable
  non protégé dans un contrôleur.

### Les stéréotypes (composants détectés par le scan)

| Annotation | Couche |
|---|---|
| `@Component` | générique |
| `@Controller` | web, renvoie des vues |
| `@RestController` | web, renvoie des données (JSON) |
| `@Service` | logique métier |
| `@Repository` | accès aux données (traduit les exceptions SQL) |
| `@Configuration` + `@Bean` | déclarer à la main un bean (ex. `RestTemplate`, `RestClient`, `NewTopic`) |

### Structure d'un projet Maven Spring Boot

```
pom.xml                         dépendances, version de Java, plugin spring-boot-maven-plugin
src/main/java/...               code
src/main/resources/
    application.properties      configuration
    templates/                  vues Thymeleaf (passent par un contrôleur)
    static/                     fichiers servis tels quels (css, js, images) : /style.css
src/test/java/...               tests
target/                         résultat de la compilation (à ne pas commiter)
```

- **`spring-boot-starter-parent`** : fixe les versions compatibles de toutes les dépendances.
- **devtools** : redémarre l'application à chaque modification (développement uniquement).
- Cycle Maven : `compile` → `test` → `package` (crée le jar) → `verify` → `install`.

### Configuration

```properties
server.port=8081
spring.application.name=servicea
produit-service.url=http://localhost:8080      # propriété perso, lue avec @Value("${produit-service.url}")
```

**Priorité** (du plus fort au plus faible) : argument `--server.port=9000` > variable d'environnement
`SERVER_PORT=9000` > `application-<profil>.properties` > `application.properties` > valeur par défaut.

- `@Value("${client.latence:0s}")` : valeur avec défaut après `:`.
- **Profils** : `application-mysql.properties` activé par `--spring.profiles.active=mysql` (TP5).
- `.properties` (`a.b.c=x`) et `.yml` (indentation) sont équivalents.

---

## 2. Spring MVC et Thymeleaf

### Chemin d'une requête

```
navigateur ─GET /hello─▶ DispatcherServlet ─▶ @Controller.hello() ─"hello"─▶ ViewResolver (Thymeleaf)
                                                                        templates/hello.html
navigateur ◀──────────────────────── HTML généré ◀──────────────────────────────┘
```

- `@Controller` : la méthode renvoie un **nom de vue** (`"hello"` → `templates/hello.html`, `"etudiant/ajout"` → sous-dossier).
- `@RestController` = `@Controller` + `@ResponseBody` : la valeur renvoyée **est** la réponse (texte ou JSON).
- `"redirect:/contacts"` : le navigateur reçoit un 302 et refait une requête GET.

### Associer une URL à une méthode

| Annotation | Méthode HTTP |
|---|---|
| `@RequestMapping("/x")` | toutes (GET, POST…) |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping` | une seule |

`@RequestMapping("/etudiant")` sur la **classe** = préfixe de toutes ses méthodes (TP3).

> Depuis Spring Boot 3, `/etudiant` et `/etudiant/` sont **deux URL différentes** (plus de correspondance
> automatique du slash final).

### Récupérer les données de la requête

| Annotation | Source | Exemple |
|---|---|---|
| `@RequestParam` | paramètre d'URL `?nom=bob` ou champ de formulaire | `@RequestParam(defaultValue="World") String name` |
| `@PathVariable` | morceau de l'URL | `/produits/{id}` → `@PathVariable Long id` |
| `@RequestBody` | corps JSON converti en objet | `@RequestBody Produit p` |
| `@RequestHeader` | en-tête HTTP | |

`@RequestParam` est **obligatoire par défaut** → absent = **400 Bad Request**. Facultatif avec `required = false` ou `defaultValue`.

### Passer des données à la vue

```java
public String affiche(Model model, @RequestParam String nom) {
    model.addAttribute("nom", nom.toUpperCase());
    return "hello";
}
```

### Thymeleaf

```html
<html xmlns:th="http://www.thymeleaf.org">
<h1 th:text="${nom}">remplacé</h1>                          <!-- texte échappé (protège du XSS) -->
<tr th:each="c : ${contacts}"><td th:text="${c.email}"></td></tr>
<p th:if="${#lists.isEmpty(contacts)}">Aucun contact</p>
<a th:href="@{/personnes/{id}(id=${p.id})}">voir</a>       <!-- URL avec variable -->
<a th:href="@{/contacts/modifier(email=${c.email})}">     <!-- → ?email=... -->
<input th:value="${contact.nom}">
<span th:text="|Bonjour ${nom}|"></span>                    <!-- substitution littérale -->
<nav th:replace="~{fragments :: navbar}"></nav>             <!-- inclure un fragment commun -->
```

| Syntaxe | Sens |
|---|---|
| `${...}` | variable du Model |
| `@{...}` | URL (ajoute le contexte de l'application) |
| `~{fichier :: fragment}` | fragment (ex. barre de navigation commune, TP5) |
| `#lists`, `#strings`, `#numbers` | fonctions utilitaires |
| `th:text` / `th:utext` | texte échappé / HTML brut (dangereux avec des données utilisateur) |

### Formulaires et motif Post/Redirect/Get

```html
<form action="/save" method="post">
  <input name="email">          <!-- c'est "name" que le serveur lit, pas "id" ni "placeholder" -->
  <input type="submit">
</form>
```

**Post/Redirect/Get (PRG)** : après un POST, on répond par `redirect:/liste` au lieu d'afficher directement
la page. Sinon F5 renvoie le formulaire (doublons). Les messages passent par `RedirectAttributes.addFlashAttribute`
(attribut qui survit à une seule redirection).

---

## 3. Spring Data JPA

### Vocabulaire

- **ORM** (Object-Relational Mapping) : faire correspondre des classes Java à des tables.
- **JPA** : la norme (annotations `jakarta.persistence.*`). **Hibernate** : l'implémentation utilisée par Spring Boot.
- **Spring Data JPA** : génère les classes d'accès aux données à partir d'interfaces.

> Spring Boot 3 : `javax.persistence` → **`jakarta.persistence`** ; pilote MySQL `com.mysql.cj.jdbc.Driver`.

### Entité

```java
@Entity
public class Contact {
    @Id                              // clé primaire (ici l'e-mail, unique)
    private String email;
    private int note;
    @ManyToOne(optional = false)     // plusieurs contacts → une personne (obligatoire)
    @JoinColumn(name = "personne_id")
    private Personne personne;
    public Contact() {}              // constructeur vide obligatoire pour JPA
}
```

| Annotation | Rôle |
|---|---|
| `@Entity` | la classe est une table |
| `@Id` | clé primaire |
| `@GeneratedValue(strategy = IDENTITY)` | clé générée par la base (auto-incrément) |
| `@Column(nullable=false, unique=true)` | contraintes de colonne |
| `@OneToMany(mappedBy="personne")` | côté « 1 » d'une relation, **inverse** (ne porte pas la clé étrangère) |
| `@ManyToOne` + `@JoinColumn` | côté « plusieurs », **propriétaire** (porte la clé étrangère) |
| `@ManyToMany` + `@JoinTable` | table de jointure |
| `@OneToOne` | relation 1-1 |
| `cascade = CascadeType.ALL` | enregistrer/supprimer le parent agit aussi sur les enfants |
| `orphanRemoval = true` | un enfant retiré de la liste est supprimé de la base |
| `fetch = LAZY / EAGER` | charger la relation à la demande / tout de suite. Par défaut : `@ManyToOne` EAGER, `@OneToMany` LAZY |

### Repository

```java
public interface ContactRepository extends JpaRepository<Contact, String> {   // <Entité, type de l'id>
    List<Contact> findByNoteLessThanOrderByNoteAsc(int seuil);                 // requête dérivée du nom
    List<Contact> findByNote(int note);
}
```

Méthodes fournies : `findAll`, `findById` (→ `Optional`), `save` (insère **ou met à jour** si l'id existe),
`deleteById`, `existsById`, `count`, `saveAll`.

**Requêtes dérivées** : `findBy`, `countBy`, `existsBy`, `deleteBy` + `And`, `Or`, `LessThan`, `GreaterThanEqual`,
`Between`, `Like`, `Containing`, `StartingWith`, `IsNull`, `IsEmpty`, `In`, `OrderBy…Asc/Desc`, `Distinct`, `Top3`.
On peut traverser une relation : `findDistinctByContactsEmail(email)`, `findByContactsIsEmpty()`.

**JPQL** (sur les entités et leurs champs, pas sur les tables) :

```java
@Query("""
    select new com.example.demo.dao.PersonneMoyenne(p, avg(c.note))
    from Personne p join p.contacts c
    group by p order by avg(c.note) desc""")
List<PersonneMoyenne> moyennesDesNotes();
```

`join` = jointure interne (exclut les personnes sans contact) ; `left join` les garde.
`@Query(nativeQuery = true)` pour du SQL brut.

### `spring.jpa.hibernate.ddl-auto`

| Valeur | Effet |
|---|---|
| `create` | recrée les tables à chaque démarrage (**données perdues**) |
| `create-drop` | idem et supprime à l'arrêt (défaut avec H2) |
| `update` | ajoute ce qui manque, garde les données |
| `validate` | vérifie que les tables correspondent, sinon erreur |
| `none` | ne touche à rien (production, avec Flyway/Liquibase) |

H2 en mémoire : `jdbc:h2:mem:contacts`, console `/h2-console`. MySQL : `jdbc:mysql://localhost:3306/Contacts`.

**Problème N+1** : charger N personnes puis accéder à leurs contacts = 1 + N requêtes. Solution : `join fetch`
ou `@EntityGraph`.

---

## 4. HTTP et API REST

### Verbes

| Verbe | Usage | Sûr (ne modifie rien) | Idempotent (rejouer = même effet) |
|---|---|---|---|
| GET | lire | oui | oui |
| POST | créer, envoyer | non | **non** |
| PUT | remplacer entièrement | non | oui |
| PATCH | modifier en partie | non | pas forcément |
| DELETE | supprimer | non | oui |

GET : données dans l'URL, visible, mis en cache. POST : données dans le corps, pas dans l'historique.

### Codes de statut

| Code | Sens |
|---|---|
| 200 OK | succès |
| 201 Created | ressource créée (réponse à un POST) |
| 204 No Content | succès sans corps |
| 301 / 302 | redirection |
| 400 Bad Request | requête invalide (paramètre manquant, JSON mal formé) |
| 401 / 403 | non authentifié / interdit |
| 404 Not Found | ressource ou URL inconnue |
| 409 Conflict | conflit (ex. id déjà utilisé) |
| 500 Internal Server Error | exception non gérée côté serveur |
| 503 Service Unavailable | service (ou dépendance) indisponible |

### REST

- Une **ressource** = une URL (`/produits/1`), manipulée avec les verbes HTTP, représentée en JSON.
- **Sans état** : chaque requête contient tout ce qu'il faut ; le serveur ne garde pas de session.
- `ResponseEntity` contrôle le code et le corps : `ResponseEntity.ok(p)`, `ResponseEntity.notFound().build()`,
  `ResponseEntity.status(201).body(p)`.
- **Jackson** convertit objets ↔ JSON automatiquement. `@JsonProperty("commande_id")` pour renommer un champ.
- Les `record` Java sont parfaits pour les données échangées : `public record Produit(Long id, String nom, double prix) {}`.
- `@ExceptionHandler` / `@ControllerAdvice` : transformer une exception en réponse HTTP propre.

### Appeler un autre service

```java
// RestClient (Spring 6.1+, recommandé)
Produit p = restClient.get().uri("/produits/{id}", id).retrieve().body(Produit.class);

// RestTemplate (plus ancien, encore très utilisé)
Produit p = restTemplate.getForObject("http://localhost:8080/produits/{id}", Produit.class, id);
```

Erreurs à gérer : `HttpClientErrorException.NotFound` (404 reçu), `ResourceAccessException` (service arrêté :
*Connection refused*, ou délai dépassé). Sans traitement → 500 chez l'appelant : la panne se propage.

---

## 5. Micro-services, instances et ports

- **Monolithe** : une seule application qui fait tout. **Micro-services** : plusieurs petites applications
  indépendantes, chacune avec sa responsabilité, sa base et son déploiement, qui communiquent par le réseau.
- **Micro-service** = le programme (le code). **Instance** = une exécution de ce programme (un processus, un port).
  Un micro-service peut avoir N instances (montée en charge, tolérance aux pannes).
- **Port** : identifie le processus qui reçoit les connexions sur une machine. Un port ne peut être ouvert
  **que par un seul processus** : deuxième instance sur 8080 → *Port 8080 was already in use* (`BindException`).
- Deux instances sur la même machine → ports différents : `--server.port=8081`.

| Avantages | Inconvénients |
|---|---|
| déploiement et montée en charge indépendants | appels réseau : lents, peuvent échouer |
| une panne reste locale (si on est résilient) | données réparties, cohérence plus difficile |
| technologies différentes possibles | supervision, traces, tests d'intégration plus complexes |
| équipes autonomes | besoin d'annuaire, de passerelle, de résilience |

Patterns associés : **découverte de services** (§8), **passerelle d'API** (point d'entrée unique),
**disjoncteur** (§9), **communication par événements** (§7), **base par service**.

---

## 6. Docker

- **Image** : modèle figé (système de fichiers + commande de démarrage). **Conteneur** : une exécution d'une image,
  isolée (son propre système de fichiers, son propre réseau, ses processus).
- Conteneur ≠ machine virtuelle : il partage le noyau de l'hôte → léger, démarre en une seconde.

### Dockerfile multi-étapes (TP1 avancé)

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build     # étape 1 : compiler
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline              # couche mise en cache tant que le pom ne change pas
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre                       # étape 2 : image finale légère, sans Maven ni sources
WORKDIR /app
COPY --from=build /src/target/hello-service.jar app.jar
EXPOSE 8080                                       # documente le port, ne publie rien
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Ports : `-p HÔTE:CONTENEUR`

```bash
docker run -p 8080:8080 hello-service     # port 8080 de la machine → port 8080 du conteneur 1
docker run -p 8081:8080 hello-service     # port 8081 de la machine → port 8080 du conteneur 2
```

Les deux conteneurs écoutent sur **8080 en interne** sans conflit : chacun a son **propre espace réseau**
(namespace). C'est le **port hôte** qui doit être unique.

### Docker Compose

```yaml
services:
  kafka:
    image: apache/kafka:3.8.0
    ports: ["9092:9092"]
    healthcheck: { test: [...], interval: 5s }
  commandes:
    build: { context: ., args: { MODULE: commandes-service } }
    environment: { SPRING_KAFKA_BOOTSTRAP_SERVERS: "kafka:29092" }   # nom du service = nom DNS
    depends_on: { kafka: { condition: service_healthy } }
    profiles: ["apps"]                                                # lancé seulement avec --profile apps
```

Dans un réseau Compose, les conteneurs se joignent **par le nom du service** (`kafka`), pas par `localhost`
(qui désigne le conteneur lui-même).

---

## 7. Kafka et la communication par événements

### Concepts

| Terme | Sens |
|---|---|
| **Broker** | serveur Kafka, stocke les messages sur disque |
| **Topic** | flux de messages nommé (`commandes-creees`) |
| **Partition** | morceau d'un topic ; **ordre garanti à l'intérieur d'une partition seulement** |
| **Offset** | position d'un message dans sa partition |
| **Clé** | choisit la partition : même clé → même partition → ordre conservé (clé = id du client) |
| **Producteur** | publie des messages |
| **Consommateur** | lit des messages |
| **Groupe de consommateurs** | instances qui se **partagent** les partitions |
| **Commit d'offset** | Kafka mémorise jusqu'où un groupe a lu |
| **Rétention** | durée de conservation (7 jours par défaut), que les messages aient été lus ou non |
| **KRaft** | mode sans ZooKeeper (Kafka gère ses métadonnées lui-même) |

### Groupes : la question classique (TP3, 1.8)

- **Même groupe** → **partage de charge** : chaque partition va à **une seule** instance ; chaque message est
  traité une fois par le groupe. Instances > partitions → les instances en trop ne reçoivent rien.
  Une instance s'arrête → **rééquilibrage**, ses partitions passent aux autres.
- **Groupes différents** → **diffusion** : chaque groupe reçoit **tous** les messages, avec ses propres offsets.

### Arrêt d'un consommateur (TP3, 1.6)

Les messages publiés pendant l'arrêt **ne sont pas perdus** : ils sont stockés, et le groupe reprend à son
dernier offset validé. Mais l'**état en mémoire** du consommateur (compteurs) est perdu → le sauvegarder ou
relire le topic depuis le début.

`auto-offset-reset: earliest | latest` ne joue que pour un groupe **sans offset** (premier démarrage).

### Garanties de livraison

| Garantie | Comment |
|---|---|
| au plus une fois | commit avant traitement (perte possible) |
| **au moins une fois** (défaut) | commit après traitement (doublons possibles → traitements **idempotents**) |
| exactement une fois | transactions Kafka + producteur idempotent |

`acks=all` : le producteur attend que le message soit bien écrit.

### Spring Kafka

```yaml
spring.kafka:
  bootstrap-servers: localhost:9092
  producer:
    value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
    properties.spring.json.add.type.headers: false        # pas de nom de classe Java dans les en-têtes
  consumer:
    group-id: clients-group
    auto-offset-reset: earliest
    value-deserializer: org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
    properties:
      spring.deserializer.value.delegate.class: org.springframework.kafka.support.serializer.JsonDeserializer
      spring.json.use.type.headers: false
      spring.json.value.default.type: com.example.clients.CommandeCreee
```

```java
kafkaTemplate.send("commandes-creees", String.valueOf(clientId), commande);     // produire

@KafkaListener(topics = "commandes-creees")                                       // consommer
public void recevoir(CommandeCreee c) { ... }

@Bean NewTopic t() { return TopicBuilder.name("commandes-creees").partitions(3).replicas(1).build(); }
```

`ErrorHandlingDeserializer` : un message illisible est écarté au lieu de bloquer la partition (*poison pill*).

### REST ou Kafka ?

| | REST | Kafka |
|---|---|---|
| Style | synchrone, requête/réponse | asynchrone, événements |
| Couplage | l'appelant connaît le service | le producteur ignore qui consomme |
| Destinataire arrêté | l'appel échoue | les messages attendent |
| N destinataires | N appels | 1 message, N groupes |
| Réponse | immédiate | cohérence « à terme » |

---

## 8. Découverte de services (Eureka)

**Problème** : adresses écrites en dur, alors que les instances sont multiples, changent d'adresse et tombent en panne.
**Solution** : un **annuaire** (service registry). Chaque instance s'**inscrit** (nom + adresse) et envoie un
**battement de cœur** (30 s) ; les clients cherchent un service **par son nom**.

```java
@SpringBootApplication @EnableEurekaServer                    // serveur (port 8761)
```

```properties
# client : il suffit du starter spring-cloud-starter-netflix-eureka-client
spring.application.name=servicea                               # nom dans l'annuaire
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
```

```java
discoveryClient.getInstances("servicea").get(0).getUri();       // découverte « à la main »

@Bean @LoadBalanced RestClient.Builder lb() { return RestClient.builder(); }
client.get().uri("http://servicea/helloWorld")...                 // nom → instance, à tour de rôle
```

- **Découverte côté client** (Eureka + Spring Cloud LoadBalancer) : le client choisit l'instance.
- **Côté serveur** (Kubernetes Service, répartiteur, API Gateway) : l'infrastructure choisit.
- **Caches** → délai avant de voir un changement (cache client 30 s, LoadBalancer 35 s, expiration 90 s).
  Eureka préfère la **disponibilité** à la cohérence (CAP : AP).
- Eureka arrêté → les clients continuent avec leur dernière copie.
- **Auto-préservation** : si beaucoup d'instances se taisent d'un coup, Eureka n'efface plus personne (suppose un problème réseau).
- Autres annuaires : Consul, ZooKeeper, etcd, DNS de Kubernetes.

---

## 9. Résilience (Resilience4j)

Un service dépend d'un autre → sa panne ou sa **lenteur** se propage (**défaillance en cascade**).
La lenteur est souvent **pire** qu'un arrêt : chaque requête bloque un thread (Tomcat : 200 threads) jusqu'à épuisement.

### Les mécanismes

| Mécanisme | Idée | Configuration (TP5) |
|---|---|---|
| **Fallback** | réponse de repli au lieu d'une erreur | `fallbackMethod = "clientFallback"` (mêmes paramètres + `Throwable`) |
| **Retry** | réessayer les erreurs passagères | `max-attempts: 3` (total), `wait-duration: 1s` |
| **Circuit Breaker** | arrêter d'appeler un service qui échoue trop | `sliding-window-size: 5`, `failure-rate-threshold: 50`, `wait-duration-in-open-state: 10s`, `permitted-number-of-calls-in-half-open-state: 2` |
| **TimeLimiter** | ne jamais attendre plus de X | `timeout-duration: 2s` (méthode qui renvoie `CompletableFuture`) |
| **Bulkhead** | limiter les appels simultanés vers un service | isole les threads |
| **RateLimiter** | limiter le débit | |

Dépendances : `resilience4j-spring-boot3` + **`spring-boot-starter-aop`** (sans AOP, les annotations sont
ignorées en silence) + actuator pour voir l'état (`/actuator/circuitbreakers`, `/actuator/health`).

### Circuit Breaker : les états

```
CLOSED ──(taux d'échec ≥ seuil sur la fenêtre)──▶ OPEN ──(wait-duration écoulée)──▶ HALF_OPEN
  ▲                                                 ▲                                   │
  └────────────(appels test réussis)────────────────┼──────────(un appel test échoue)───┘
```

- **CLOSED** : normal, les appels passent et sont comptés.
- **OPEN** : appels refusés **immédiatement** (`CallNotPermittedException` → fallback), aucun appel réseau →
  le service malade peut récupérer, l'appelant répond vite.
- **HALF_OPEN** : quelques appels de test pour vérifier le retour du service.
- Le calcul commence après `minimum-number-of-calls` (100 par défaut, ramené à la taille de la fenêtre).
- Par défaut OPEN → HALF_OPEN se fait au **premier appel** après le délai.

### L'ordre compte (piège observé au TP5)

Ordre par défaut : `Retry( CircuitBreaker( RateLimiter( TimeLimiter( Bulkhead( appel ) ) ) ) )`.
Avec le fallback sur `@CircuitBreaker`, le fallback attrape l'erreur **avant** Retry → **Retry ne réessaie jamais**.
Corrections : mettre le fallback sur `@Retry`, ou changer l'ordre :

```yaml
resilience4j.circuitbreaker.circuit-breaker-aspect-order: 1   # plus petit = plus à l'extérieur
resilience4j.retry.retry-aspect-order: 2                      # → CircuitBreaker( Retry( appel ) )
```

Mesures : Client arrêté → 3 tentatives, fallback en ~2 s ; après 5 requêtes → OPEN, fallback en 0 s.
Client lent (10 s) → avec TimeLimiter 2 s : 3 × 2 s + 2 × 1 s ≈ 8 s puis fallback.

### Bonnes pratiques

- Toujours des **délais** (timeout) sur les appels réseau, aussi dans le client HTTP (`setReadTimeout`).
- Retry : peu de tentatives, attente **exponentielle** avec aléa, seulement sur erreurs passagères et opérations **idempotentes**.
- Retry seul sur un service mort = **amplification** de la panne → combiner avec le Circuit Breaker.
- Le fallback doit être **utile** (valeur par défaut, cache, message clair).

---

## 10. Concurrence : section critique et verrous

- **Condition de course** (*race condition*) : le résultat dépend de l'ordre d'exécution des threads.
  Exemple classique **« vérifier puis agir »** : deux threads voient la fourchette libre, les deux la prennent.
- **Section critique** : morceau de code qui accède à une ressource partagée ; doit être exécuté par
  **un seul thread à la fois** (exclusion mutuelle) et de façon **atomique**.
- Un serveur web traite les requêtes sur **plusieurs threads** (Tomcat) → un contrôleur singleton qui modifie
  un état partagé doit le protéger.

| Outil Java | Usage |
|---|---|
| `synchronized` (méthode ou bloc) | verrou implicite sur l'objet ; `wait()` / `notifyAll()` pour attendre une condition |
| `ReentrantLock` | verrou explicite : `lock()` / `unlock()` dans un `finally`, `tryLock(délai)`, équité possible |
| `AtomicInteger`, `AtomicLong` | compteurs sans verrou |
| `ConcurrentHashMap` | map partagée entre threads |
| `BlockingQueue` | file producteur/consommateur (`put`, `poll(délai)`) |
| `volatile` | visibilité d'une variable entre threads (pas d'atomicité) |

Règles :
- **Ne jamais faire d'appel réseau en tenant un verrou** (risque d'interblocage distribué, leçon du projet).
- Libérer dans un `finally` (rendre les fourchettes même si le repas est interrompu).
- Les bugs de concurrence sont **rares** et difficiles à reproduire : élargir la fenêtre (pause entre « vérifier »
  et « prendre », `RaceWindow` du projet) et faire des tests de stress.

---

## 11. Interblocage et famine — les philosophes

### Le problème

N philosophes autour d'une table, une fourchette entre chaque voisin. Pour manger, il faut **ses deux fourchettes**.
P_i utilise F_i (gauche) et F_(i+1 mod N) (droite). Cycle : réfléchir → avoir faim → manger → réfléchir.

### Interblocage (deadlock)

Tous attendent une ressource tenue par un autre, plus personne n'avance. Exemple : les 5 prennent leur gauche
en même temps, puis attendent la droite pour toujours.

**Conditions de Coffman** (toutes les 4 sont nécessaires) :
1. **Exclusion mutuelle** : une fourchette n'a qu'un détenteur.
2. **Détention et attente** : on garde la gauche en attendant la droite.
3. **Pas de réquisition** : on ne peut pas reprendre une fourchette.
4. **Attente circulaire** : P0 attend P1 qui attend … P4 qui attend P0.

**Casser une des conditions** :

| Solution | Condition cassée |
|---|---|
| Les deux fourchettes ou rien (superviseur, TP2 avancé, projet 3.2) | détention et attente |
| Ordre global : toujours la fourchette de plus petit numéro d'abord (ZooKeeper, projet 3.4) | attente circulaire |
| Au plus N-1 philosophes à table | attente circulaire |
| Jetons avec priorité, le moins prioritaire cède (projet 3.3) | pas de réquisition |
| Délai d'attente : rendre la gauche si la droite ne vient pas | détention et attente |

### Famine (starvation)

Le système avance, mais **un** philosophe n'est jamais servi (ses voisins passent toujours avant lui).
« Les deux ou rien » **n'empêche pas** la famine. Remèdes : **file d'attente / tickets** (le plus ancien d'abord,
TP2 avancé), **horloge de Lamport** (projet), fourchettes sales qu'on doit céder (Chandy–Misra).

**Interblocage ≠ famine** : interblocage = personne n'avance ; famine = certains n'avancent jamais.
**Livelock** : tout le monde s'agite (prend, rend, reprend) sans progresser.

### Les versions réalisées

| Version | Où | Principe | Limites |
|---|---|---|---|
| Philosophes gâtés | projet partie 1 | chacun a ses fourchettes, pas de partage | aucune |
| Superviseur naïf | projet partie 2 | gauche puis droite, en gardant la gauche | interblocage, course, restitution par un autre |
| Superviseur « paire » sans verrou | projet 3.1 | les deux d'un coup | condition de course |
| Superviseur verrouillé | projet 3.2, TP2 avancé | les deux d'un coup, section critique | point unique de défaillance, famine sans file |
| Superviseur Kafka | TP3 avancé | demandes et accords par topics ; un seul consommateur → pas besoin de verrou | idem |
| Jetons + Lamport | projet 3.3 | un jeton par fourchette, demandes horodatées, préemption | jeton perdu si son détenteur meurt |
| Chandy–Misra sur Kafka | TP3 avancé | fourchettes sales/propres, sans superviseur | idem |
| ZooKeeper | projet 3.4 | un verrou distribué par fourchette, ordre global | dépend d'un service central (répliqué) |

### Centralisé vs distribué

| | Centralisé (superviseur) | Distribué |
|---|---|---|
| Simplicité | simple | protocole complexe |
| Point unique de défaillance | oui | non |
| Goulot d'étranglement | oui | non (communication entre voisins) |
| Messages | 2 par repas (+ réessais) | ~2N par repas (jetons) ; quelques-uns entre voisins (Chandy–Misra) |

---

## 12. Systèmes distribués : temps, jetons, coordination

### Pas d'horloge commune

Les horloges des machines ne sont pas synchronisées et les messages ont des délais variables : on ne peut pas
ordonner les événements avec l'heure. On utilise un **ordre logique**.

### Horloge de Lamport

Chaque processus a un compteur `c` :
1. avant chaque événement local ou envoi : `c = c + 1` ;
2. chaque message emporte la valeur `c` ;
3. à la réception d'un message de date `t` : `c = max(c, t) + 1`.

- Propriété : si a **précède causalement** b (a → b), alors `C(a) < C(b)`. **La réciproque est fausse** :
  `C(a) < C(b)` ne prouve pas que a a causé b (les **horloges vectorielles** le permettent).
- **Ordre total** : on trie par (horloge, identifiant du processus) pour départager les égalités.
- Usages dans le projet : trier les événements du moniteur, écarter les événements hors ordre, décider quelle
  demande de jeton est prioritaire (la plus petite date, puis le plus petit id).

### Protocole à jetons (projet 3.3)

- Chaque fourchette a **un jeton unique** → exclusion mutuelle tant qu'il n'est pas dupliqué.
- Un affamé diffuse une demande horodatée ; le détenteur cède le jeton à la demande la plus prioritaire,
  sauf s'il mange. **Préemption** : un affamé qui n'a pas commencé cède aussi au plus prioritaire → pas d'attente circulaire.
- Pannes réseau : demande réémise avec la même date, jeton réémis jusqu'à l'**accusé de réception**,
  **numéro de transfert** pour ignorer les doublons.
- Limite : si le détenteur d'un jeton meurt, le jeton est perdu (le régénérer demande un **consensus**).

### Chandy–Misra (TP3 avancé)

Fourchette **sale** après un repas, **propre** quand on la reçoit. À une demande : si sale et pas en train de
manger → la nettoyer et la donner (la redemander si on a faim) ; sinon différer. Au départ, chaque fourchette
chez le voisin de plus petit numéro, sale → graphe de priorités **sans cycle** → ni interblocage ni famine.

### ZooKeeper et verrous distribués (projet 3.4)

- Service de **coordination** répliqué : petit système de fichiers de **nœuds** (znodes), cohérent grâce au consensus (ZAB).
- **Nœud éphémère** : supprimé quand la session du client expire (client mort → verrou libéré automatiquement).
- **Nœud séquentiel** : numéro croissant ajouté au nom → file d'attente équitable.
- Verrou Curator `InterProcessMutex` : chaque demandeur crée un nœud éphémère séquentiel ; le plus petit numéro
  a le verrou, les autres surveillent leur prédécesseur.
- Comparaison mesurée (N = 5) : jetons 866 repas, 8,6 ms d'attente ; ZooKeeper 172 repas, 62,8 ms, mais
  verrous libérés automatiquement en cas de crash.

### Notions générales

- **Théorème CAP** : en cas de partition réseau, choisir entre **cohérence** (C) et **disponibilité** (A).
  Eureka : AP. ZooKeeper : CP.
- **Idempotence** : rejouer une opération ne change pas le résultat (`PUT`, `DELETE`, demande avec identifiant).
  Indispensable dès qu'il y a des réessais ou une livraison « au moins une fois ».
- **Réponse perdue** : le serveur a agi mais le client ne le sait pas → il réessaie → il faut reconnaître la
  demande répétée (superviseur idempotent du projet).
- **Détection de panne** : par battements de cœur et délais ; on ne peut jamais distinguer avec certitude un
  processus mort d'un processus lent.
- **Bail (lease)** : une ressource est prêtée pour une durée limitée et récupérée à l'expiration.

---

## 13. Master–Worker et calcul parallèle

- Le **Master** découpe le travail, distribue les tâches aux **Workers**, rassemble les résultats partiels.
- **Degré des nœuds** : partition par nœud (v → partition v mod P) ; chaque Worker reçoit les arcs qui touchent
  ses nœuds et ne compte que **ses propres** extrémités → pas de double comptage. Vérification : Σ degrés = 2|E|.
- **Accessibilité s → t** : parcours en largeur (BFS) **par niveaux** ; chaque Worker étend la frontière de ses
  nœuds, le Master fusionne et s'arrête quand t est atteint ou que la frontière est vide.
- **Pannes** : délai + relance de la tâche sur un autre Worker ; copie **spéculative** si un Worker est lent
  (le premier résultat gagne) ; tâches déterministes et résultats fusionnés une seule fois (idempotence).

**Loi d'Amdahl** : si une fraction p du travail est parallélisable, l'accélération maximale avec N Workers est

```
S(N) = 1 / ((1 - p) + p / N)          et S(∞) = 1 / (1 - p)
```

Mesure du projet : 2 millions d'arcs, 350 ms avec 1 Worker, 240 ms avec 4 (accélération 1,46), 4 ms en séquentiel :
**transférer coûte plus que calculer**. Paralléliser ne vaut le coup que si le calcul domine la communication.

---

## 14. DevOps : Kubernetes, CI/CD, supervision

### Kubernetes

| Objet | Rôle |
|---|---|
| **Pod** | un ou plusieurs conteneurs déployés ensemble |
| **Deployment** | N pods identiques et interchangeables, mises à jour progressives |
| **StatefulSet** | pods avec **identité stable** (nom `philo-0`, `philo-1`… et DNS stable) — utilisé pour les philosophes |
| **Service** | adresse stable + répartition vers les pods ; *headless* = un nom DNS par pod |
| **ConfigMap / Secret** | configuration / données sensibles injectées en variables ou fichiers |
| **Sondes** | `livenessProbe` (redémarrer si bloqué), `readinessProbe` (n'envoyer du trafic que si prêt) → `/actuator/health` |
| **Ressources** | `requests` / `limits` en CPU et mémoire |

### CI/CD (GitHub Actions, fichier `.github/workflows/ci.yml`)

- **CI** (intégration continue) : à chaque push, compiler et lancer les tests (`mvn verify`).
- **CD** (livraison continue) : construire les images Docker et les publier (ghcr.io) si tout passe.
- Le projet valide aussi la configuration : manifests Kubernetes (`kubeconform`), `docker compose config`, Prometheus (`promtool`).

### Supervision

- **Actuator** : `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`.
- **Micrometer** : bibliothèque de métriques (compteurs, jauges, minuteurs) exposées à Prometheus.
- **Prometheus** : collecte les métriques à intervalle régulier, déclenche des **alertes**.
- **Grafana** : tableaux de bord à partir de Prometheus.
- Les trois piliers de l'observabilité : **métriques**, **logs**, **traces**.

---

## 15. Tests

| Outil | Pour |
|---|---|
| **JUnit 5** | `@Test`, `@BeforeEach`, `@RepeatedTest(3)` |
| **AssertJ** | `assertThat(x).isEqualTo(…)`, `.containsExactly(…)`, `.hasSize(…)` |
| `@SpringBootTest` | démarrer toute l'application (test d'intégration) ; `webEnvironment = RANDOM_PORT` pour un vrai serveur |
| `@WebMvcTest(Ctrl.class)` | seulement la couche web, rapide |
| **MockMvc** | simuler des requêtes : `mvc.perform(get("/x")).andExpect(status().isOk())`, `view().name(…)`, `model().attribute(…)`, `jsonPath("$.nom")`, `redirectedUrl(…)`, `flash().attribute(…)` |
| `@DataJpaTest` | seulement JPA, sur une base H2 en mémoire, annulée après chaque test |
| `TestRestTemplate` | appeler le vrai serveur de test |
| `MockRestServiceServer` | simuler le service distant appelé par `RestClient` / `RestTemplate` |
| `@EmbeddedKafka` | un broker Kafka en mémoire pour les tests |
| **Mockito** | `mock(…)`, `when(…).thenReturn(…)`, `verify(…)` — simuler une dépendance |
| **Awaitility** | attendre une condition asynchrone : `await().atMost(20, SECONDS).untilAsserted(…)` |
| `@DirtiesContext` | recréer le contexte Spring entre les tests (état partagé) |

Pyramide des tests : beaucoup de tests **unitaires** (rapides), moins de tests d'**intégration**, peu de tests de bout en bout.
Rendre le code testable : injecter les dépendances (interfaces, lambdas) plutôt que de les créer dedans
(ex. `Superviseur` simulé dans `PhilosopheTest`, envoi Kafka remplacé par une liste).
Les tests montrent la présence de bugs, pas leur absence : pour un protocole concurrent, la **vérification formelle**
(TLA+, model checking) explore tous les entrelacements.

---

## 16. Pièges fréquents

| Piège | Symptôme | Solution |
|---|---|---|
| Contrôleur hors du package de la classe principale | 404 partout | sous-package de la classe `@SpringBootApplication` |
| Nom de vue ≠ nom du fichier (casse : `Hello.html` vs `"hello"`) | marche sous Windows, échoue dans le jar / sous Linux | même casse partout |
| `/etudiant` vs `/etudiant/` | 404 depuis Spring Boot 3 | lien avec le slash, ou `@RequestMapping({"", "/"})` |
| `@RequestParam` absent | 400 Bad Request | `defaultValue` ou `required = false` |
| `javax.persistence` avec Spring Boot 3 | ne compile pas | `jakarta.persistence` |
| `save()` avec un id existant | écrase l'enregistrement | `existsById` avant d'ajouter |
| Afficher une page après un POST | F5 = doublon | Post/Redirect/Get |
| `ddl-auto=create` | données perdues à chaque démarrage | `update` ou migrations |
| Deux constructeurs dans un bean | *No default constructor found* | `@Autowired` sur l'un des deux |
| Deux beans du même type | *expected single matching bean* | `@Qualifier` / `@Primary` |
| Même port pour deux instances | *Port 8080 was already in use* | `--server.port=…` / `-p 8081:8080` |
| `localhost` dans un conteneur | connexion refusée | nom du service Compose (`kafka:29092`) |
| Producteur et consommateur Kafka avec des classes différentes | erreur de désérialisation (en-tête de type) | `add.type.headers: false` + `value.default.type` |
| Consommateur Kafka en `latest` démarré après l'envoi | message manqué | `earliest`, ou attendre l'assignation des partitions |
| Plus d'instances que de partitions dans un groupe | des instances ne reçoivent rien | augmenter le nombre de partitions |
| Resilience4j sans `spring-boot-starter-aop` | annotations ignorées sans erreur | ajouter la dépendance |
| Fallback sur `@CircuitBreaker` + `@Retry` | Retry ne réessaie jamais | fallback sur Retry, ou changer l'ordre des aspects |
| `@TimeLimiter` sur une méthode synchrone | ne s'applique pas | retourner un `CompletableFuture` |
| `RestTemplate` sans timeout | attente infinie sur un service lent | `setConnectTimeout` / `setReadTimeout` |
| Appel réseau sous verrou | interblocage entre deux services | préparer sous verrou, envoyer après |
| Mockito avec un JDK trop récent | *Mockito cannot mock this class* | interface/lambda à la place, ou JDK 17/21 |

---

## 17. Questions types et réponses courtes

**Différence entre `@Controller` et `@RestController` ?**
`@Controller` renvoie un nom de vue rendu par Thymeleaf ; `@RestController` renvoie directement les données (JSON).

**Que fait `@SpringBootApplication` ?**
`@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan` sur le package courant et ses sous-packages.

**Qu'est-ce que l'injection de dépendances ?**
Spring crée les objets et fournit à chacun ceux dont il a besoin (par le constructeur), au lieu que l'objet les crée lui-même.

**`@RequestParam`, `@PathVariable`, `@RequestBody` ?**
Paramètre `?x=` ou champ de formulaire ; morceau de l'URL `/produits/{id}` ; corps JSON converti en objet.

**Rôle du `Model` ?**
Transporter les données du contrôleur vers la vue : `model.addAttribute("nom", valeur)` → `${nom}`.

**GET ou POST ?**
GET lit, données dans l'URL, idempotent, en cache. POST envoie/crée, données dans le corps, non idempotent.

**Que fournit `JpaRepository` ?**
Le CRUD complet (`save`, `findById`, `findAll`, `deleteById`, `count`…) plus les requêtes dérivées du nom des méthodes.

**`mappedBy` ?**
Indique le côté inverse d'une relation : la clé étrangère est gérée par le champ nommé dans l'autre entité.

**Micro-service vs instance ?**
Le micro-service est le programme ; une instance est une exécution de ce programme (un processus sur un port).

**Pourquoi la 2ᵉ instance ne démarre pas sur le même port ?**
Un port ne peut être ouvert en écoute que par un seul processus ; l'OS refuse le second `bind`.

**Que signifie `-p 8081:8080` ?**
Le port 8081 de la machine est redirigé vers le port 8080 du conteneur.

**Pourquoi deux conteneurs peuvent écouter sur 8080 ?**
Chaque conteneur a son propre espace réseau ; seul le port hôte doit être unique.

**Combien de requêtes HTTP pour `GET /client/produit/1` ?**
Deux : curl → client-service, puis client-service → produit-service.

**Et si produit-service est arrêté ?**
`ResourceAccessException` (*Connection refused*) chez client-service ; sans traitement → 500 (la panne se propage).

**Les messages Kafka publiés pendant l'arrêt d'un consommateur sont-ils perdus ?**
Non : stockés par Kafka, relus au redémarrage depuis le dernier offset validé du groupe.

**Même groupe vs groupes différents ?**
Même groupe : partage des partitions, chaque message traité une fois. Groupes différents : chacun reçoit tout.

**Pourquoi une clé de message ?**
Même clé → même partition → ordre conservé pour cette clé.

**À quoi sert Eureka ?**
Annuaire : les services s'y inscrivent et se trouvent par leur nom, sans adresse en dur ; permet plusieurs instances et la répartition de charge.

**Que fait `@LoadBalanced` ?**
Remplace le nom du service dans l'URL (`http://servicea`) par l'adresse d'une de ses instances, à tour de rôle.

**Les états d'un Circuit Breaker ?**
CLOSED (normal), OPEN (appels refusés tout de suite), HALF_OPEN (appels de test). OPEN quand le taux d'échec dépasse le seuil.

**Pourquoi HALF_OPEN ?**
Pour vérifier prudemment, avec quelques appels, que le service est revenu avant de tout rouvrir.

**Retry : combien de tentatives avec `max-attempts: 3` ?**
3 au total (1 appel + 2 nouvelles tentatives), ~2 s avec `wait-duration: 1s`.

**Pourquoi Retry peut aggraver une panne ?**
Il multiplie les requêtes vers un service déjà en difficulté ; d'où le Circuit Breaker.

**Pourquoi un timeout ?**
Un service lent bloque des threads ; sans délai, l'appelant finit par ne plus répondre du tout.

**Les 4 conditions de l'interblocage ?**
Exclusion mutuelle, détention et attente, pas de réquisition, attente circulaire.

**Interblocage vs famine ?**
Interblocage : personne n'avance. Famine : le système avance mais un processus n'est jamais servi.

**Comment éviter l'interblocage chez les philosophes ?**
Deux fourchettes ou rien, ordre global de prise, au plus N-1 à table, ou jetons avec priorité.

**Comment éviter la famine ?**
File d'attente / tickets (le plus ancien d'abord), horodatage de Lamport, fourchettes sales à céder.

**Règles de l'horloge de Lamport ?**
+1 avant chaque événement ou envoi ; le message porte l'horloge ; à la réception `max(local, reçu) + 1`. Ordre total : (horloge, id).

**Avantage et défaut du superviseur ?**
Simple et facile à rendre correct ; mais point unique de défaillance et goulot d'étranglement.

**Pourquoi ZooKeeper libère-t-il les verrous d'un client mort ?**
Les verrous sont des nœuds éphémères, supprimés quand la session du client expire.

**Que dit la loi d'Amdahl ?**
L'accélération est limitée par la partie séquentielle : `S(N) = 1 / ((1-p) + p/N)`.

**Différence CI et CD ?**
CI : compiler et tester à chaque modification. CD : construire et publier (ou déployer) automatiquement ce qui a passé la CI.

**Deployment vs StatefulSet ?**
Deployment : pods interchangeables. StatefulSet : identité et nom DNS stables par pod.

---

## 18. Aide-mémoire des commandes

### Maven / Spring Boot

```bash
mvn spring-boot:run                                              # lancer
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
mvn test                                                         # tests
mvn package -DskipTests                                          # créer le jar
mvn verify                                                       # compiler + tous les tests
java -jar target/app.jar --server.port=8081
```

### curl

```bash
curl "http://localhost:8080/hello?name=Alice"
curl -X POST http://localhost:8080/produits -H "Content-Type: application/json" -d '{"id":4,"nom":"Telephone","prix":800}'
curl -i ...                    # affiche aussi le code et les en-têtes
curl -w ' %{http_code}' ...    # affiche le code à la fin
```

### Docker

```bash
docker build -t hello-service .
docker images
docker run -d --name hello1 -p 8080:8080 hello-service
docker ps                       # conteneurs en cours
docker logs -f hello1
docker stop hello1 && docker rm hello1      # ou docker rm -f hello1
docker compose up -d            # lancer le fichier docker-compose.yml
docker compose --profile apps up -d --build
docker compose logs -f clients
docker compose down
```

### Kafka (dans le conteneur `kafka`)

```bash
docker exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic commandes-creees
docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic commandes-creees --from-beginning
docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group clients-group
```

Interface web : <http://localhost:8090> (Kafka UI).

### Où lancer quoi dans ce dépôt

| TP | Commande |
|---|---|
| Spring Boot TP1 à TP5 | `cd SpringBoot/TPx/code && mvn spring-boot:run` → <http://localhost:8080> |
| Avancé TP1 | `cd SpringBoot-Avance/TP01-Instances-Docker/code && docker build -t hello-service .` |
| Avancé TP2 | `produit-service` et `client-service` avec `mvn spring-boot:run` ; philosophes : `./philosophes/lancer.sh` |
| Avancé TP3 | `docker compose up -d`, puis les 3 services ; philosophes : `./philosophes-kafka/lancer.sh` et `lancer-distribue.sh` |
| Avancé TP4 | `./lancer.sh` → Eureka sur <http://localhost:8761> |
| Avancé TP5 | `service-client` puis `service-commande` ; état : <http://localhost:8080/actuator/circuitbreakers> |
| Projet | `cd PROJET/dining-philosophers && ./scripts/run-local.sh TOKEN` → <http://localhost:8080> |

Les réponses détaillées aux questions de chaque TP sont dans son fichier `REPONSES.md`.
