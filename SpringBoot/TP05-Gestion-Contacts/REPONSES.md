# TP5 — Gestion de contacts (Spring Data JPA)

## Lancer

```bash
cd SpringBoot/TP05-Gestion-Contacts/code
mvn spring-boot:run                                    # base H2 en mémoire, rien à installer
mvn spring-boot:run -Dspring-boot.run.profiles=mysql   # MySQL comme dans le sujet (base "Contacts")
```

Ouvrir <http://localhost:8080/>. Des personnes et des contacts d'exemple sont créés au démarrage
(`DonneesInitiales`). Console H2 : <http://localhost:8080/h2-console> (URL JDBC `jdbc:h2:mem:contacts`, utilisateur `sa`).
Tests : `mvn test` (16 tests).

## Structure (architecture en couches)

```
entities/   Personne, Contact             → les tables (couche modèle)
dao/        PersonneRepository,           → accès à la base (couche DAO / persistance)
            ContactRepository, PersonneMoyenne
web/        Ctr (contacts),               → reçoit les requêtes, prépare le Model (couche web)
            PersonneController
templates/  fragments.html (navbar), index, liste, add, delete, personnes/*
DonneesInitiales.java                      → données d'exemple au démarrage
```

## Partie 1 — Version de base

| Élément | Rôle |
|---|---|
| `@Entity` | la classe devient une table |
| `@Id @GeneratedValue` | clé primaire générée automatiquement |
| `JpaRepository<Contact, Long>` | fournit sans rien écrire `findAll`, `findById`, `save`, `deleteById`, `count`… |
| `@Autowired` | Spring injecte le repository (on ne fait jamais `new ContactRepository()`) |
| `spring.jpa.hibernate.ddl-auto=create` | Hibernate crée les tables au démarrage (et efface les données) |
| `th:each="contact : ${contacts}"` | Thymeleaf répète la ligne `<tr>` pour chaque contact |

Valeurs de `ddl-auto` : `create` (recrée à chaque démarrage), `create-drop` (supprime à l'arrêt),
`update` (ajoute ce qui manque, garde les données), `validate` (vérifie seulement), `none`.

**Spring Boot 3 : `javax.persistence` devient `jakarta.persistence`.** Le code du sujet (javax) ne compile
plus avec Spring Boot 3. Même chose pour le pilote MySQL : `com.mysql.cj.jdbc.Driver` (l'ancien `com.mysql.jdbc.Driver` est obsolète).

**Améliorations par rapport au code du sujet :**
- **Post/Redirect/Get** : après un POST, on renvoie `redirect:/contacts` au lieu d'afficher directement la liste.
  Sinon, un F5 renvoie le formulaire et crée un doublon. Les messages passent par `RedirectAttributes`
  (attributs *flash*, qui survivent à une seule redirection).
- `@GetMapping` / `@PostMapping` au lieu de `@RequestMapping` : une suppression ne doit pas pouvoir se faire par un simple lien GET.
- Injection par constructeur plutôt que `@Autowired` sur un champ (champ `final`, plus facile à tester).
- Note vérifiée (entier entre 0 et 20) au lieu d'un `Integer.parseInt` qui plante sur « abc ».

## Partie 2 — Navbar et recherches

- **Navbar** : écrite une seule fois dans `fragments.html` (`th:fragment="navbar"`) et incluse partout
  avec `th:replace="~{fragments :: navbar}"`. Une modification du menu s'applique à toutes les pages.
- **Contacts mal notés** : `/contacts/mal-notes?seuil=10` (note < seuil, 10 par défaut).
- **Contacts ayant une note donnée** : `/contacts/note?note=15`.

Ces recherches utilisent des **requêtes dérivées** : Spring Data lit le nom de la méthode et écrit la requête.

```java
List<Contact> findByNoteLessThanOrderByNoteAsc(int seuil);   // WHERE note < ? ORDER BY note
List<Contact> findByNoteOrderByEmailAsc(int note);           // WHERE note = ? ORDER BY email
```

Mots-clés utiles : `And`, `Or`, `Between`, `LessThan`, `GreaterThanEqual`, `Like`, `Containing`,
`StartingWith`, `IsNull`, `IsEmpty`, `In`, `OrderBy…Asc/Desc`, `Distinct`, `Top3`, `countBy`, `existsBy`, `deleteBy`.

## Partie 3 — Personne 1 —— 0..* Contact

```
Personne (id, nom, prenom, adresse)  1 ──────── 0..*  Contact (email [clé], nom, note)
```

```java
// côté Personne : le côté « inverse »
@OneToMany(mappedBy = "personne", cascade = CascadeType.ALL, orphanRemoval = true)
private List<Contact> contacts;

// côté Contact : le côté « propriétaire », qui porte la clé étrangère personne_id
@ManyToOne(optional = false)          // multiplicité 1 : un contact a forcément une personne
@JoinColumn(name = "personne_id")
private Personne personne;
```

- **E-mail unique** : l'e-mail devient la **clé primaire** de `Contact` (`@Id private String email`),
  donc `JpaRepository<Contact, String>`. La base garantit l'unicité. Comme `save()` sur un id existant
  fait une **mise à jour**, l'ajout vérifie d'abord `existsById` pour ne pas écraser un contact.
- **`mappedBy`** : dit que la clé étrangère est gérée par le champ `personne` de `Contact` (une seule colonne, pas de table de jointure).
- **`cascade = ALL`** : enregistrer/supprimer une personne enregistre/supprime ses contacts.
- **`orphanRemoval = true`** : un contact retiré de la liste est supprimé de la base.
- On a gardé le champ `nom` du contact (de la partie 1) en plus de `email` et `note` du diagramme.

### Les requêtes demandées

| Requête | URL | Implémentation |
|---|---|---|
| Ajout / modification / suppression d'une personne | `/personnes`, `/personnes/ajout`, `/personnes/modifier?id=` | `save()`, `delete()` (cascade sur les contacts) |
| Ajout / modification / suppression d'un contact | `/ajout`, `/contacts/modifier?email=`, `/delete` | `save()`, retrait de la liste + `orphanRemoval` |
| Personne qui possède un contact | `/contacts/proprietaire?email=` | `findDistinctByContactsEmail(email)` |
| Personnes sans contact | `/personnes/sans-contact` | `findByContactsIsEmptyOrderByNomAsc()` |
| Meilleure moyenne des notes | `/personnes/meilleure-moyenne` | requête JPQL ci-dessous |

```java
@Query("""
    select new com.example.demo.dao.PersonneMoyenne(p, avg(c.note))
    from Personne p join p.contacts c
    group by p
    order by avg(c.note) desc
    """)
List<PersonneMoyenne> moyennesDesNotes();
```

- **JPQL** travaille sur les **entités et leurs champs** (`Personne`, `p.contacts`), pas sur les tables.
- `join p.contacts` est une jointure interne : les personnes sans contact sont exclues (pas de moyenne).
- `select new …PersonneMoyenne(...)` construit directement un objet résultat (ici un `record`).
- En cas d'égalité, le contrôleur garde **toutes** les personnes qui ont la meilleure moyenne.

Avec les données d'exemple : Claire Martin (18 et 17 → **17,50**) est première.

## Questions fréquentes

**Pourquoi `Serializable` ?** Pas obligatoire pour JPA ; utile si l'objet est mis en session HTTP ou en cache.

**Pourquoi un constructeur vide ?** JPA crée les objets par réflexion avec le constructeur sans argument.

**Différence `findById` / `getReferenceById` ?** `findById` lit la base et renvoie un `Optional` ;
`getReferenceById` renvoie un proxy sans lire la base (exception plus tard si l'id n'existe pas).

**Problème N+1** : la liste des personnes affiche le nombre de contacts de chacune → une requête par personne.
Solution : `join fetch` en JPQL ou `@EntityGraph`.
