# TP3 — Plusieurs contrôleurs, vues rangées en dossiers

## Lancer

```bash
cd SpringBoot/TP03/code
mvn spring-boot:run
```

Ouvrir <http://localhost:8080/>. Tests : `mvn test`.

## Structure

```
web/Controleur.java     /                              → index.html
web/CtrEtudiant.java    /etudiant/, /etudiant/ajout…   → homeEtudiant.html, etudiant/ajout.html…
web/CtrMatiere.java     /matiere/,  /matiere/ajout…    → homeMatiere.html,  matiere/ajout.html…
templates/
├── index.html, homeEtudiant.html, homeMatiere.html
├── etudiant/ajout.html, supp.html
└── matiere/ajout.html, supp.html
```

## Ce qu'il faut comprendre

**Un contrôleur par domaine.** Plutôt qu'un seul gros contrôleur, on en fait un par sujet
(étudiants, matières). Le code est mieux rangé et chaque classe a une seule responsabilité.

**`@RequestMapping` sur la classe = préfixe.** Dans `CtrEtudiant` :

```java
@RequestMapping("/etudiant")       // sur la classe
public class CtrEtudiant {
    @RequestMapping("/ajout")      // sur la méthode
    public String ajout() { return "etudiant/ajout"; }
}
```

L'URL complète est la concaténation : `/etudiant` + `/ajout` = `/etudiant/ajout`.

**Le nom de vue peut contenir un dossier.** `return "etudiant/ajout"` → Thymeleaf charge
`templates/etudiant/ajout.html`. On peut ainsi avoir deux fichiers `ajout.html` sans conflit.

**Deux méthodes `index()` dans deux classes différentes** : aucun problème, ce qui doit être unique
c'est le couple (URL, méthode HTTP). Si deux méthodes avaient la même URL, Spring refuserait de démarrer
(`Ambiguous mapping`).

**Piège du slash final (Spring Boot 3).** La méthode `index()` de `CtrEtudiant` répond à `/etudiant/`
(préfixe `/etudiant` + `/`). Depuis Spring Boot 3, `/etudiant` (sans slash) **n'est plus** considéré
comme identique → 404. C'est pour ça que les liens de `index.html` pointent vers `etudiant/` avec le slash.
Pour accepter les deux, on peut écrire `@RequestMapping({"", "/"})`.

**Liens relatifs dans les sous-pages.** Sur `/etudiant/`, le lien `href="ajout"` donne `/etudiant/ajout`.
Les liens « Retour » utilisent un chemin absolu (`/etudiant/`) pour marcher depuis n'importe quelle page.
