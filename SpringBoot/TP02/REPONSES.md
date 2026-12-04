# TP2 — Navigation entre plusieurs pages

## Lancer

```bash
cd SpringBoot/TP02/code
mvn spring-boot:run
```

Ouvrir <http://localhost:8080/>, cliquer sur les liens. Tests : `mvn test`.

## Ce qu'il faut comprendre

Le TP reprend le TP1 avec une page d'accueil qui contient des liens vers deux autres pages.

| URL | Méthode du contrôleur | Vue renvoyée |
|---|---|---|
| `/` | `index()` | `templates/index.html` |
| `/page1` | `page1()` | `templates/page1.html` |
| `/page2` | `page2()` | `templates/page2.html` |

**Un lien = une nouvelle requête GET.** Cliquer sur `<a href="page1">` fait envoyer
`GET /page1` par le navigateur. Le serveur ne « se souvient » pas qu'on était sur l'accueil :
HTTP est **sans état**, chaque requête est traitée indépendamment.

**Lien relatif ou absolu :**
- `href="page1"` est **relatif** : il est résolu par rapport à l'URL courante. Depuis `/`, il donne `/page1`.
  Depuis `/dossier/x`, il donnerait `/dossier/page1`.
- `href="/"` est **absolu** (commence par `/`) : il ramène toujours à la racine du site.

**Pages statiques ou templates ?** Ces pages n'ont rien de dynamique. On pourrait les mettre dans
`static/` (servies directement, URL `/page1.html`) sans contrôleur. Les mettre dans `templates/`
oblige à passer par le contrôleur, ce qui permettra plus tard d'y injecter des données (TP4).

**Pourquoi `charset="UTF-8"` ?** Le sujet utilise `ISO-8859-1`. Les fichiers sont enregistrés en UTF-8
par l'éditeur et Spring Boot répond en UTF-8 : déclarer ISO-8859-1 fait mal afficher les accents.
