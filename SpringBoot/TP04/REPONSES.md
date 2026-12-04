# TP4 — Formulaire, `@RequestParam`, `Model` et Thymeleaf

## Lancer

```bash
cd SpringBoot/TP04/code
mvn spring-boot:run
```

Ouvrir <http://localhost:8080/>, taper un nom, valider : la page affiche `Hello ALICE`.
On peut aussi tester directement <http://localhost:8080/affiche?nom=bob>. Tests : `mvn test`.

## Le cycle complet

```
1. GET /           → index.html (formulaire)
2. l'utilisateur tape "alice" et clique sur Envoyez
3. POST /affiche   corps : nom=alice
4. CtrHello.affiche(model, "alice")
      nom = "ALICE"
      model.addAttribute("nom", "ALICE")
      return "hello"
5. Thymeleaf remplace th:text="${nom}" par ALICE → <h1>Hello ALICE</h1>
```

## Ce qu'il faut comprendre

**Le formulaire HTML.**
- `action="/affiche"` : l'URL appelée à la validation ;
- `method="post"` : les données partent dans le **corps** de la requête, pas dans l'URL ;
- `name="nom"` : c'est **ce nom** que le serveur utilise pour retrouver la valeur.
  Le `id` et le `placeholder` ne servent qu'à l'affichage. (Le sujet écrit `placehold`, c'est une faute :
  l'attribut s'appelle `placeholder`.)

**`@RequestParam(name = "nom") String nom`** récupère le paramètre `nom`, qu'il vienne d'un formulaire POST
ou de l'URL (`?nom=bob`). Par défaut il est **obligatoire** : sans lui, Spring répond **400 Bad Request**.
Pour le rendre facultatif : `@RequestParam(defaultValue = "World")` ou `required = false`.

**`Model`** est un sac de données que le contrôleur remplit pour la vue :
`model.addAttribute("nom", nom)` → dans la vue, `${nom}` vaut `"ALICE"`.

**Thymeleaf** : `xmlns:th="http://www.thymeleaf.org"` déclare les attributs `th:`.
`th:text="${nom}"` remplace le contenu de la balise par la valeur, en **échappant** le HTML :
si l'utilisateur tape `<script>`, il s'affiche comme du texte et ne s'exécute pas (protection XSS).
`th:utext` n'échappe pas, à éviter avec des données utilisateur.

**`System.out.println(nom)`** : la valeur s'affiche dans la console du serveur, pas dans le navigateur.
En vrai projet on utilise un logger (`LoggerFactory.getLogger(...)`).

**GET ou POST ?**

| | GET | POST |
|---|---|---|
| Données | dans l'URL (`?nom=bob`) | dans le corps |
| Visible / historique / favori | oui | non |
| Usage | lire, rechercher | envoyer, créer, modifier |
| Rejouable sans risque | oui (idempotent) | non (le navigateur demande confirmation) |

Ici `@RequestMapping` accepte les deux, c'est pour ça que `/affiche?nom=bob` marche aussi.
