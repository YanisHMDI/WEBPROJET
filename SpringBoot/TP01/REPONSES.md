# TP1 — Premier projet Spring Boot

## Lancer

```bash
cd SpringBoot/TP01/code
mvn spring-boot:run
```

Puis ouvrir <http://localhost:8080/>, <http://localhost:8080/hello> et <http://localhost:8080/bye>.
Tests : `mvn test`.

## Structure

```
code/
├── pom.xml                                   dépendances : web, thymeleaf, devtools, test
└── src/main/
    ├── java/com/example/demo/
    │   ├── Tp1Application.java               point d'entrée (@SpringBootApplication)
    │   └── web/Controleur.java               associe chaque URL à une vue
    └── resources/
        ├── templates/index.html, hello.html, bye.html
        ├── static/                           fichiers servis tels quels (css, images)
        └── application.properties            configuration
```

## Ce qu'il faut comprendre

**`@SpringBootApplication`** regroupe trois annotations :
- `@Configuration` : la classe peut déclarer des beans ;
- `@EnableAutoConfiguration` : Spring Boot configure tout seul ce qu'il trouve dans le classpath
  (spring-boot-starter-web → Tomcat embarqué sur le port 8080 + Spring MVC ; thymeleaf → moteur de vues) ;
- `@ComponentScan` : Spring cherche les composants (`@Controller`, `@Service`…) dans le package
  `com.example.demo` **et ses sous-packages**. C'est pour ça que `Controleur` est dans `com.example.demo.web` :
  s'il était dans un package à côté (ex. `com.example.web`), il ne serait pas trouvé et on aurait des 404.

**`SpringApplication.run(...)`** démarre le contexte Spring et le serveur Tomcat, puis rend la main.
Le message `A tester !!!!` s'affiche donc **après** le démarrage du serveur, à la fin des logs.

**`@Controller` + `@RequestMapping("/hello")`** : quand le navigateur demande `/hello`, Spring appelle
la méthode `hello()`. Elle renvoie la chaîne `"hello"`, qui n'est pas le texte affiché mais le **nom de la vue** :
Thymeleaf charge `templates/hello.html`.

Chemin d'une requête :

```
navigateur ──GET /hello──▶ DispatcherServlet ──▶ Controleur.hello() ──"hello"──▶ Thymeleaf
                                                          templates/hello.html ◀──┘
navigateur ◀──────────────── page HTML ─────────────────────────────────────────────┘
```

**Attention à la casse** : le sujet montre un fichier `Hello.html` mais la méthode renvoie `"hello"`.
Sous Windows/macOS ça marche (système de fichiers insensible à la casse), mais une fois empaqueté
dans le jar ou sous Linux, la vue n'est pas trouvée. Ici le fichier s'appelle `hello.html`.

**`@RequestMapping` sans méthode HTTP** accepte GET, POST, PUT… On verra plus tard `@GetMapping`
et `@PostMapping` qui sont plus précis.

**devtools** redémarre l'application automatiquement quand on modifie le code (pratique en développement,
jamais embarqué en production).

**URL inconnue** (ex. `/toto`) : pas de méthode associée → erreur 404 (page « Whitelabel Error Page »).
