# TP1 — Instances d'un micro-service Spring Boot et Docker

Code : [`code/`](code/) — micro-service `hello-service`.
Tests : `cd code && mvn test`.

## 1. Premier micro-service

```java
@RestController
public class HelloController {
    @GetMapping("/hello")
    public String hello(@RequestParam(defaultValue = "World") String name) {
        return "Hello " + name + "!";
    }
}
```

- `@RestController` = `@Controller` + `@ResponseBody` : la valeur renvoyée est **le corps de la réponse**
  (texte ou JSON), pas un nom de vue comme dans les TP Thymeleaf.
- `defaultValue = "World"` rend le paramètre facultatif.

```bash
cd code && mvn spring-boot:run
curl "http://localhost:8080/hello?name=Alex"    # Hello Alex!
curl "http://localhost:8080/hello"              # Hello World!
```

J'ai ajouté `/instance` qui renvoie le port, le nom de machine et le PID, pour voir **quelle** instance répond.

## 2. Deuxième instance sur le même port

Résultat observé dans le second terminal :

```
***************************
APPLICATION FAILED TO START
***************************
Description:
Web server failed to start. Port 8080 was already in use.
```

1. **Que se passe-t-il ?** La seconde instance démarre Spring, puis s'arrête au moment de lancer Tomcat.
2. **Message** : `Port 8080 was already in use` (en dessous : `java.net.BindException: Address already in use`).
3. **Problème** : conflit de port.
4. **Pourquoi ?** Sur une machine, un port TCP (pour une adresse IP donnée) ne peut être **ouvert en écoute
   que par un seul processus**. Le système d'exploitation l'a déjà attribué à la première instance ;
   il refuse le second `bind()`. Sinon il ne saurait pas à quel processus livrer les requêtes arrivant sur 8080.

## 3. Deux instances sur des ports différents

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
# ou avec le jar : java -jar target/hello-service.jar --server.port=8081
curl "http://localhost:8080/hello?name=Alice"   # Hello Alice!
curl "http://localhost:8081/hello?name=Bob"     # Hello Bob!
```

Observé avec `/instance` : `{"port":8080,"pid":11526}` et `{"port":8081,"pid":11556}` → deux processus distincts.

1. **Même code ?** Oui : même jar, même classe, seul un paramètre de configuration (`server.port`) change.
2. **Micro-service vs instance** : le **micro-service** est le programme (le code, une fonctionnalité métier :
   « dire bonjour »). Une **instance** est une exécution de ce programme : un processus, avec sa mémoire et son port.
   Un micro-service peut avoir 0, 1 ou N instances (pour tenir la charge ou survivre à une panne).
3. **Rôle du port** : il identifie **quel processus** reçoit les requêtes sur la machine. L'adresse d'une
   instance = IP + port. Avec plusieurs instances, il faut un mécanisme pour répartir les appels entre elles
   (répartiteur de charge, annuaire de services : voir TP4 Eureka).

Priorité de configuration (du plus fort au plus faible) : argument `--server.port=…` > variable
d'environnement `SERVER_PORT` > `application.properties` > valeur par défaut 8080.

## 4. Conteneuriser

[`code/Dockerfile`](code/Dockerfile) en deux étapes (*multi-stage*) :
1. image `maven` : compile et produit le jar ;
2. image `eclipse-temurin:17-jre` : ne contient que Java et le jar (pas de Maven ni de sources) → image plus petite et plus sûre.

```bash
docker build -t hello-service .
docker images                          # hello-service   latest   487MB
docker run -p 8080:8080 hello-service
curl "http://localhost:8080/hello?name=Alice"
```

- **Image** : modèle figé (système de fichiers + commande de démarrage). **Conteneur** : une exécution d'une image.
- `EXPOSE 8080` documente le port écouté dans le conteneur ; il **ne publie rien** tout seul.
- `.dockerignore` évite d'envoyer `target/` dans le contexte de construction.

## 5. Plusieurs instances avec Docker

```bash
docker run -p 8080:8080 hello-service
docker run -p 8081:8080 hello-service
```

Observé :

```
hello1  0.0.0.0:8080->8080/tcp   /instance → {"port":8080,"hote":"f1f7d9ed5bbc","pid":1}
hello2  0.0.0.0:8081->8080/tcp   /instance → {"port":8080,"hote":"06f3dee45bab","pid":1}
```

1. Les deux commandes lancent la **même image**, seule la publication de port change.
2. **`8080:8080`** = `PORT_HÔTE:PORT_CONTENEUR` : ce qui arrive sur le port 8080 de la machine est redirigé
   vers le port 8080 du conteneur.
3. **`8081:8080`** : le port 8081 de la machine est redirigé vers le port 8080 **du second conteneur**.
4. **Pourquoi les deux peuvent utiliser 8080 en interne ?** Chaque conteneur a **son propre espace réseau**
   (namespace réseau Linux) : sa propre interface, sa propre IP, sa propre table de ports. Les deux 8080
   ne sont pas sur la même « machine » réseau, donc pas de conflit. On le voit : les deux répondent
   `"port":8080` mais avec des noms d'hôte différents, et chacun est le processus `pid 1` de son conteneur.
5. **Port hôte vs port conteneur** : le port du conteneur est celui où l'application écoute, visible
   seulement dans le réseau du conteneur. Le port hôte est celui ouvert sur la vraie machine, accessible de
   l'extérieur ; Docker fait la redirection (NAT). C'est le **port hôte qui doit être unique** :
   `docker run -p 8080:8080` une seconde fois échouerait avec `port is already allocated`.

Commandes utiles : `docker ps`, `docker logs <nom>`, `docker stop <nom>`, `docker rm -f <nom>`,
`docker run -d` (en arrière-plan), `--name hello1`, `-e SERVER_PORT=9000` (variable d'environnement).
