# TP5 — Résilience des micro-services avec Resilience4j

```
code/
├── service-client/    :8081   GET /clients/{id} → {"id":1,"nom":"Alice"}
│                              POST /admin/latence?ms=10000 → simule un service lent (section 8)
└── service-commande/  :8080   GET /commandes/{id}        Retry + Circuit Breaker + fallback
                               GET /commandes/async/{id}  + TimeLimiter (sections 9 et 10)
                               GET /commandes/appels      nombre d'appels réellement envoyés à service-client
                               /actuator/circuitbreakers, /actuator/health : état du disjoncteur
```

Tests : `cd code && mvn verify` (ils simulent panne et lenteur, et vérifient tentatives, ouverture du circuit et timeout).

```bash
cd code/service-client   && mvn spring-boot:run     # terminal 1
cd code/service-commande && mvn spring-boot:run     # terminal 2
curl http://localhost:8080/commandes/10            # Commande 10 pour le client Alice
```

Dépendances ajoutées à service-commande : `resilience4j-spring-boot3` 2.2.0, `resilience4j-timelimiter` 2.2.0,
**`spring-boot-starter-aop`** (indispensable : les annotations fonctionnent par AOP ; sans elle elles sont ignorées
sans aucun message d'erreur) et `spring-boot-starter-actuator` pour voir l'état du disjoncteur.

## 1. Question — impact de l'arrêt du service Client

Commande **dépend** de Client : chaque requête sur Commande déclenche un appel HTTP synchrone vers Client.
Si Client est arrêté, Commande ne peut plus construire sa réponse → elle échoue aussi. La panne **se propage**
(défaillance en cascade). Avec une chaîne A → B → C → D, la panne de D fait tomber toute la chaîne.

## 4. Provoquer une panne (sans Resilience4j)

1. **Que se passe-t-il ?** `GET /commandes/10` renvoie **500 Internal Server Error**.
2. **Exception** : `org.springframework.web.client.ResourceAccessException: I/O error on GET request for
   "http://localhost:8081/clients/1": Connection refused` (cause : `java.net.ConnectException`).
3. **Commande peut-il répondre correctement ?** Non, alors que Commande lui-même fonctionne : il dépend entièrement de Client.
4. **Souhaitable ?** Non. Une panne d'un service secondaire ne devrait pas rendre tout le système inutilisable.
   On préfère un service **dégradé** (réponse partielle) à pas de service du tout.

## 5. Fallback

```java
@CircuitBreaker(name = "clientService", fallbackMethod = "clientFallback")
public String getCommande(Long id) { ... }

public String clientFallback(Long id, Throwable exception) {          // mêmes paramètres + l'exception
    return "Service Client indisponible. Commande " + id + " traitée en mode dégradé.";
}
```

1. **Commande tombe-t-il encore en erreur ?** Non : **200 OK**.
2. **Réponse** : `Service Client indisponible. Commande 10 traitée en mode dégradé.`
3. **Intérêt** : l'appelant reçoit une réponse utilisable (valeur par défaut, cache, message clair) au lieu d'une
   erreur ; la panne est **contenue**. Le fallback doit avoir la **même signature** que la méthode + un `Throwable`
   en dernier, et le même type de retour.

## 6. Retry

```yaml
resilience4j.retry.instances.clientService:
  max-attempts: 3      # nombre TOTAL d'appels (1 + 2 nouvelles tentatives)
  wait-duration: 1s
```

**Piège observé avec le code exact du sujet.** Par défaut, Resilience4j imbrique les mécanismes ainsi :
`Retry( CircuitBreaker( appel ) )`. Comme le **fallback est sur `@CircuitBreaker`**, c'est lui qui attrape
l'erreur et renvoie le message de repli : `@Retry` voit un **succès** et ne réessaie jamais. Mesuré :

```
appel 1 (0.0s) appels réels à service-client = 1
appel 2 (0.0s) appels réels = 2 ...          → 1 seule tentative par requête, aucun log RETRY
```

**Correction** (dans `application.yml`) : on met le Circuit Breaker à l'extérieur, `CircuitBreaker( Retry( appel ) )` :

```yaml
resilience4j:
  circuitbreaker.circuit-breaker-aspect-order: 1   # plus petit = plus à l'extérieur
  retry.retry-aspect-order: 2
```

(Autre solution : mettre le `fallbackMethod` sur `@Retry` et pas sur `@CircuitBreaker`.)

Mesuré avec la correction, Client arrêté :

```
RETRY : tentative 1 échouée (ResourceAccessException), nouvel essai dans PT1S
RETRY : tentative 2 échouée (ResourceAccessException), nouvel essai dans PT1S
Fallback pour la commande 10 : ... Connection refused
appel 1 (2.1s) appels réels = 3
```

1. **Combien de tentatives ?** **3** (`max-attempts` compte le premier appel).
2. **Temps avant le fallback ?** Environ **2 s** : 2 attentes de 1 s entre les 3 tentatives (la connexion refusée est immédiate).
3. **Pourquoi Retry est utile ?** Pour les **pannes passagères** : coupure réseau d'une fraction de seconde,
   redémarrage d'une instance, pic de charge. La 2ᵉ ou 3ᵉ tentative réussit, l'utilisateur ne voit rien.

**Attention** : face à un service **complètement** arrêté, Retry multiplie la charge par 3 (amplification de la panne).
Bonnes pratiques : attente **exponentielle** (`enable-exponential-backoff`), avec un peu d'aléa, ne réessayer que
les erreurs passagères (`retry-exceptions`, pas une 404) et seulement les opérations **idempotentes** (un GET oui,
un paiement non).

## 7. Circuit Breaker

```
                 taux d'échec ≥ 50 % sur les 5 derniers appels
       ┌────────┐ ─────────────────────────────────────▶ ┌──────┐
       │ CLOSED │                                        │ OPEN │  appels refusés immédiatement
       └────────┘ ◀───────┐                    ┌─────── └──────┘  (fallback, aucun appel réseau)
          ▲               │ les 2 appels test   │ 10 s écoulées
          │               │ réussissent         ▼
          │            ┌───────────┐  un appel test échoue
          └────────────│ HALF_OPEN │ ───────────────────────▶ OPEN
                       └───────────┘
```

Mesuré (Client arrêté, ordre corrigé) :

```
appels 1 à 5 : 2 s chacun, 3 appels réels chacun (15 au total)
State transition from CLOSED to OPEN
appels 6, 7 : 0.0 s, aucun appel réel — « Circuit OUVERT : appel refusé sans contacter service-client »
```

Puis Client redémarré, après 10 s :

```
State transition from OPEN to HALF_OPEN
State transition from HALF_OPEN to CLOSED     ← après 2 appels réussis
```

1. **États** : `CLOSED` (normal, les appels passent et sont comptés), `OPEN` (les appels sont refusés tout de suite),
   `HALF_OPEN` (quelques appels de test). Il existe aussi `DISABLED`, `FORCED_OPEN` et `METRICS_ONLY`.
2. **Pourquoi OPEN ?** Sur la fenêtre glissante des **5 derniers appels**, le taux d'échec a atteint **50 %**.
   Le calcul ne commence qu'après `minimum-number-of-calls` appels (100 par défaut, ramené à la taille de la fenêtre, donc 5 ici).
3. **Quand il est OPEN** : chaque appel lève immédiatement `CallNotPermittedException`, transformée en fallback.
   **Aucune requête n'est envoyée** au service malade : il peut récupérer, et l'appelant répond en quelques ms au lieu d'attendre.
4. **Pourquoi HALF_OPEN ?** Pour **tester prudemment** si le service est revenu, avec un nombre limité d'appels
   (`permitted-number-of-calls-in-half-open-state: 2`), sans tout rouvrir d'un coup.
5. **`wait-duration-in-open-state`** (10 s) : durée minimale en OPEN avant d'essayer HALF_OPEN.
   Par défaut le passage se fait **au premier appel** après ces 10 s (l'actuator affiche encore OPEN tant que
   personne n'appelle) ; `automatic-transition-from-open-to-half-open-enabled: true` le fait tout seul.

## 8. Service lent

Client avec 10 s de latence (`POST /admin/latence?ms=10000`, au lieu de modifier le code avec `Thread.sleep`).

1. **Constat** : `GET /commandes/10` répond correctement… **au bout de 10 s**. Ni Retry ni Circuit Breaker ne
   réagissent : il n'y a pas d'erreur, seulement de la lenteur. Le `RestTemplate` du sujet n'a **aucun délai
   d'attente** : il pourrait attendre indéfiniment.
2. / 3. **Plusieurs appels simultanés** : 5 appels lancés en même temps → les 5 répondent après 10 s. Chaque requête
   **bloque un thread** de Tomcat pendant 10 s. Tomcat a 200 threads : à partir de 20 requêtes par seconde, tous les
   threads sont occupés à attendre Client, et Commande **ne répond plus à personne**, même pour des pages qui
   n'utilisent pas Client. Un service lent est plus dangereux qu'un service arrêté : la connexion refusée échoue en
   quelques ms, la lenteur épuise les ressources.

## 9. Timeout (TimeLimiter)

```yaml
resilience4j.timelimiter.instances.clientService:
  timeout-duration: 2s
  cancel-running-future: true
```

`@TimeLimiter` ne fonctionne qu'avec un type de retour **asynchrone** (`CompletableFuture`) : d'où l'endpoint
`/commandes/async/{id}` qui fait l'appel dans `CompletableFuture.supplyAsync(...)`.

Mesuré, Client lent (10 s) :

```
RETRY : tentative 1 échouée (TimeoutException), nouvel essai dans PT1S
RETRY : tentative 2 échouée (TimeoutException), nouvel essai dans PT1S
Fallback : java.util.concurrent.TimeoutException: TimeLimiter 'clientService' recorded a timeout exception.
→ réponse dégradée en 8 s (3 × 2 s + 2 × 1 s) au lieu de 10 s, et avec un fallback
```

**Comparaison** : sans TimeLimiter, on attend toute la lenteur du service. Avec, on borne le temps d'attente et la
lenteur devient une **erreur** que Retry et Circuit Breaker savent traiter (si les timeouts se répètent, le circuit
s'ouvre et on répond en quelques ms).

**Limite** : `cancel-running-future` annule le `CompletableFuture`, mais la requête HTTP déjà partie continue dans
son thread. Il faut **aussi** des délais au niveau du client HTTP :
`new RestTemplateBuilder().setConnectTimeout(Duration.ofSeconds(1)).setReadTimeout(Duration.ofSeconds(2)).build()`.
Le Circuit Breaker peut aussi compter les **appels lents** comme des échecs : `slow-call-duration-threshold: 2s`,
`slow-call-rate-threshold: 50`.

## 10. Combiner les mécanismes

Ordre obtenu ici : `CircuitBreaker( Retry( TimeLimiter( appel ) ) )`.

| Scénario | Ce qu'on observe |
|---|---|
| Client OK | réponse normale, rapide |
| Client arrêté, circuit fermé | 3 tentatives, fallback après ~2 s ; chaque requête compte pour **1** échec dans le disjoncteur |
| Client arrêté, après 5 requêtes | circuit **OPEN** : fallback immédiat, plus aucun appel réseau |
| Client redémarré, avant 10 s | toujours fallback (circuit ouvert), alors que Client marche |
| Client redémarré, après 10 s | HALF_OPEN, 2 appels test réussis → CLOSED, retour à la normale |
| Client lent (10 s), endpoint async | chaque tentative coupée à 2 s → fallback en ~8 s ; si ça se répète, le circuit s'ouvre |
| Client lent, endpoint synchrone | aucune protection : 10 s par requête, threads bloqués |

À retenir :
- **Timeout** : ne jamais attendre indéfiniment.
- **Retry** : pour les erreurs passagères, en nombre limité, avec attente croissante.
- **Circuit Breaker** : arrêter d'appeler un service qui ne va pas bien, et tester son retour.
- **Fallback** : toujours renvoyer quelque chose d'utile.
- L'**ordre** des mécanismes change le comportement (voir section 6).
- Autres mécanismes de Resilience4j : **Bulkhead** (limiter le nombre d'appels simultanés vers un service pour
  ne pas épuiser tous les threads) et **RateLimiter** (limiter le débit).

## Application — les philosophes

Un philosophe ou une fourchette peut devenir indisponible ou très lent. Comment continuer à fonctionner ?

- **Timeout sur chaque demande de fourchette** : un philosophe ne reste pas bloqué indéfiniment ; s'il n'obtient
  pas ses deux fourchettes à temps, il **rend celle qu'il a** et réessaie plus tard (évite aussi l'interblocage).
- **Retry avec attente aléatoire croissante** : si les voisins réessaient tous au même instant, ils se gênent à
  nouveau ; un délai aléatoire les désynchronise.
- **Circuit Breaker par voisin / vers le superviseur** : si le superviseur ne répond plus, on arrête de le
  bombarder ; le philosophe passe en mode « je réfléchis » (fallback) et réessaie en HALF_OPEN.
- **Bail (lease) sur les fourchettes** : une fourchette est prêtée pour une durée limitée. Si son détenteur tombe
  en panne pendant qu'il mange, le superviseur (ou le voisin) la récupère à l'expiration, sinon ses voisins
  seraient privés pour toujours.
- **Détection de panne** par battements de cœur (comme Eureka, TP4) : un philosophe silencieux est considéré
  absent, ses fourchettes sont libérées, et on l'ignore dans le calcul des voisins.
- **Superviseur redondant** (plusieurs instances, état partagé dans une base ou ZooKeeper) pour qu'il ne soit
  plus un point unique de défaillance — ou version distribuée sans superviseur.
- **Idempotence** : une demande répétée (réponse perdue puis Retry) ne doit pas attribuer deux fois les fourchettes :
  chaque demande porte un identifiant (fait dans le TP3 et dans le projet).

Le projet (`PROJET/dining-philosophers`, parties 3.3 et 4) applique plusieurs de ces idées : réémission des
demandes, accusés de réception des jetons, abandon d'une demande bloquée et tests de pannes.
