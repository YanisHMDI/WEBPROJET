---
marp: true
---

<!--
paginate: true
style: |
  /* ---------- Base ---------- */
  section {
    font-family: "Avenir Next", "Segoe UI", "Helvetica Neue", Arial, sans-serif;
    font-size: 26px;
    line-height: 1.45;
    color: #1f2937;
    background: #fbfaf6;
    padding: 76px 70px 50px;
    align-content: flex-start;
    justify-content: flex-start;
  }
  section::before {
    content: "";
    position: absolute;
    top: 0; left: 0; right: 0;
    height: 8px;
    background: linear-gradient(90deg, #1e3a5f, #f59e0b);
  }
  section::after {
    content: attr(data-marpit-pagination) " / " attr(data-marpit-pagination-total);
    color: #94a3b8;
    font-size: 16px;
  }
  header {
    top: 30px; left: 70px; right: auto; height: auto;
    padding: 3px 12px;
    border-radius: 999px;
    background: #e8eef6;
    color: #1e3a5f;
    font-size: 14px;
    font-weight: 700;
    letter-spacing: .08em;
    text-transform: uppercase;
  }
  h1 { color: #1e3a5f; font-size: 1.45em; margin: 0 0 18px; }
  h1::after {
    content: "";
    display: block;
    width: 64px; height: 5px;
    margin-top: 10px;
    border-radius: 3px;
    background: #f59e0b;
  }
  h3 { color: #1e3a5f; font-size: 1em; margin: 0 0 6px; }
  strong { color: #b45309; }
  ul li::marker { color: #f59e0b; }
  ol li::marker { color: #1e3a5f; font-weight: 700; }
  li { margin: 4px 0; }
  section > p:has(> img) { margin: 6px 0 0; text-align: center; }

  /* ---------- Encadrés ---------- */
  blockquote {
    margin: 18px 0 0;
    padding: 14px 22px;
    border-left: 6px solid #f59e0b;
    border-radius: 10px;
    background: #fff4dc;
    color: #374151;
  }
  blockquote p { margin: 0; }
  blockquote h3:not(:first-child) { margin-top: 16px; }
  blockquote p + p, blockquote ul { margin-top: 8px; }

  /* ---------- Code ---------- */
  code {
    padding: 1px 6px;
    border-radius: 6px;
    background: #e8eef6;
    color: #1e3a5f;
    font-size: .85em;
  }
  :is(pre, marp-pre) {
    margin: 10px 0 0;
    padding: 16px 22px;
    border: 1px solid #e2e8f0;
    border-left: 5px solid #1e3a5f;
    border-radius: 12px;
    background: #ffffff;
    color: #1f2937;
    font-size: 20px;
    line-height: 1.5;
    box-shadow: 0 6px 18px rgba(15, 23, 42, .06);
  }
  :is(pre, marp-pre) code {
    padding: 0;
    background: none;
    color: inherit;
    font-size: 1em;
    font-family: Menlo, "SF Mono", Consolas, "Liberation Mono", "DejaVu Sans Mono", monospace;
  }
  :is(pre, marp-pre) [class*="hljs-"] { color: inherit; font-style: normal; }
  :is(pre, marp-pre) :is(.hljs-keyword, .hljs-literal) { color: #7c3aed; }
  :is(pre, marp-pre) .hljs-string { color: #15803d; }
  :is(pre, marp-pre) .hljs-comment { color: #64748b; font-style: italic; }
  :is(pre, marp-pre) :is(.hljs-title, .hljs-attr, .hljs-built_in) { color: #1d4ed8; }
  :is(pre, marp-pre) .hljs-number { color: #b45309; }
  :is(pre, marp-pre) :is(.hljs-type, .hljs-meta) { color: #0e7490; }
  section.petit-code :is(pre, marp-pre) { font-size: 18px; line-height: 1.35; }

  /* ---------- Tableaux ---------- */
  table {
    display: table;
    width: 100%;
    margin-top: 10px;
    overflow: visible;
    font-size: 22px;
    border-collapse: separate;
    border-spacing: 0;
    border-radius: 12px;
    box-shadow: 0 4px 14px rgba(15, 23, 42, .08);
  }
  table th {
    padding: 8px 18px;
    border: none;
    background: #1e3a5f;
    color: #fff;
    font-weight: 600;
    text-align: left;
  }
  table td {
    padding: 8px 18px;
    border: none;
    border-top: 1px solid #e5e7eb;
    background: #fff;
  }
  table tr:nth-child(2n) td { background: #f5f7fa; }
  table tr:first-child th:first-child { border-top-left-radius: 12px; }
  table tr:first-child th:last-child { border-top-right-radius: 12px; }
  table tr:last-child td:first-child { border-bottom-left-radius: 12px; }
  table tr:last-child td:last-child { border-bottom-right-radius: 12px; }
  table td strong { color: #dc2626; }

  /* ---------- Diapos de titre ---------- */
  section.titre {
    align-content: center;
    justify-content: center;
    background: linear-gradient(135deg, #1e3a5f 0%, #0f172a 100%);
    color: #e2e8f0;
  }
  section.titre::before { display: none; }
  section.titre h1 { color: #fff; font-size: 2em; line-height: 1.15; margin-bottom: 8px; }
  section.titre h1::after { width: 110px; margin-top: 16px; }
  section.titre h2 { color: #fbbf24; border: none; font-size: 1.25em; margin: 0 0 30px; }
  section.titre strong { color: #fbbf24; }
  section.titre ul li::marker { color: #fbbf24; }
  section.titre p:last-child { color: #94a3b8; font-size: .8em; }

  /* ---------- Deux colonnes ---------- */
  section.deux {
    display: grid;
    grid-template-columns: 1fr 1fr;
    column-gap: 34px;
    row-gap: 16px;
    align-content: start;
  }
  section.deux > * { margin: 0; min-width: 0; }
  section.deux > :is(h1, p:not(:has(img)), pre, marp-pre) { grid-column: 1 / -1; }
  section.deux > p:has(img) { display: flex; align-items: center; justify-content: center; }
  section.deux > blockquote {
    border-left: none;
    border-top: 6px solid #1e3a5f;
    background: #fff;
    box-shadow: 0 6px 18px rgba(15, 23, 42, .10);
    font-size: .9em;
  }
  section.deux > blockquote:nth-of-type(2) { border-top-color: #f59e0b; }
  section.deux > ul {
    display: grid;
    gap: 12px;
    align-content: center;
    padding: 0;
    list-style: none;
  }
  section.deux > ul > li {
    margin: 0;
    padding: 10px 18px;
    border-left: 5px solid #f59e0b;
    border-radius: 10px;
    background: #fff;
    box-shadow: 0 4px 14px rgba(15, 23, 42, .07);
  }

  /* Pastilles des TP */
  section.tp > p:last-child strong {
    display: inline-block;
    padding: 0 12px;
    border-radius: 999px;
    background: #e8eef6;
    color: #1e3a5f;
    font-size: .9em;
  }

  /* Avant / après (3.1 et 3.2) */
  section.avant-apres > blockquote:nth-of-type(1) { border-top-color: #dc2626; }
  section.avant-apres > blockquote:nth-of-type(2) { border-top-color: #16a34a; }
  section.avant-apres > blockquote p:last-child { margin-top: 10px; font-size: 1.15em; font-weight: 600; }
  section.avant-apres > blockquote:nth-of-type(1) p:last-child strong { color: #dc2626; }
  section.avant-apres > blockquote:nth-of-type(2) p:last-child strong { color: #16a34a; }

  /* ---------- Étapes numérotées ---------- */
  section.etapes ol {
    display: grid;
    grid-auto-flow: column;
    grid-auto-columns: 1fr;
    gap: 34px;
    margin: 16px 0 0;
    padding: 0;
    list-style: none;
    counter-reset: etape;
  }
  section.etapes ol > li {
    position: relative;
    margin: 0;
    padding: 52px 16px 14px;
    border-top: 5px solid #1e3a5f;
    border-radius: 12px;
    background: #fff;
    box-shadow: 0 6px 18px rgba(15, 23, 42, .08);
    font-size: .8em;
    line-height: 1.4;
    counter-increment: etape;
  }
  section.etapes ol > li::before {
    content: counter(etape);
    position: absolute;
    top: 12px; left: 16px;
    width: 30px; height: 30px;
    border-radius: 50%;
    background: #f59e0b;
    color: #1e3a5f;
    font-size: 17px;
    font-weight: 700;
    line-height: 30px;
    text-align: center;
  }
  section.etapes ol > li:not(:last-child)::after {
    content: "→";
    position: absolute;
    z-index: 1;
    top: 50%; right: -30px;
    width: 26px; height: 26px;
    transform: translateY(-50%);
    border-radius: 50%;
    background: #1e3a5f;
    color: #fff;
    font-size: 16px;
    font-weight: 700;
    line-height: 26px;
    text-align: center;
  }
  section.etapes ol > li strong { display: block; margin-bottom: 2px; color: #1e3a5f; }
  section.etapes ol + ul { margin-top: 26px; }
-->

<!-- _class: titre -->
<!-- _paginate: false -->

![bg right:40% 70%](images-diaporama/table-ronde.svg)

# Le dîner des philosophes

## en micro-services

Projet Spring Boot · CY Tech · **Hamoudi · Litim**

Spring Boot · Kafka · ZooKeeper · Docker · Kubernetes

---

<!-- _class: deux -->
<!-- _header: Le sujet -->

# 5 philosophes, 5 fourchettes

Pour manger, un philosophe a besoin des **deux fourchettes** posées à côté de lui.

![h:360](images-diaporama/table-ronde.svg)

- **Conflit** : deux philosophes prennent la même fourchette
- **Interblocage** : tout le monde attend, plus personne ne mange
- **Famine** : un philosophe ne mange jamais

Le projet : faire manger les philosophes **à travers le réseau**, sans aucun de ces trois problèmes.

---

<!-- _class: deux tp -->
<!-- _header: Avant le projet -->

# On a commencé par les TP

> ### Spring Boot : les bases
> - **TP1** · une première page web
> - **TP2** · des liens entre plusieurs pages
> - **TP3** · plusieurs contrôleurs
> - **TP4** · des formulaires (Thymeleaf)
> - **TP5** · une base de données (JPA)

> ### Spring Boot avancé : les micro-services
> - **TP1** · plusieurs instances, Docker
> - **TP2** · des services qui s'appellent
> - **TP3** · des messages avec Kafka
> - **TP4** · un annuaire de services
> - **TP5** · résister aux pannes

Dans le projet, on réutilise **Docker** **les appels REST** **Kafka** **Resilience4j** **Thymeleaf**

---

<!-- _header: Architecture -->

# Trois programmes qui se parlent

![w:1100](images-diaporama/architecture.svg)

> **Trait plein** : nos trois micro-services, de petits programmes Spring Boot indépendants. **Pointillés** : des serveurs qu'on utilise.

---

<!-- _header: Le philosophe -->

# La vie d'un philosophe, en boucle

```java
void unRepas() throws InterruptedException {
    pause();                                      // 1. il pense
    publier("HUNGRY", List.of());                 // 2. il a faim…
    List<Integer> tenues = fourchettes.prendre(); //    …attend ses fourchettes
    publier("EATING", tenues);                    // 3. il mange
    pause();
    publier("DONE", tenues);                      // 4. il a fini…
    fourchettes.rendre();                         //    …rend les fourchettes
}
```

> D'une partie à l'autre, **une seule chose change** : la façon de prendre et de rendre les fourchettes. C'est l'interface `Fourchettes`, avec une version par partie, choisie par `philo.mode`.

---

<!-- _header: Partie 1 · Moniteur et horloges -->

# Remettre les événements dans l'ordre

Chaque philosophe a son propre **compteur**, l'horloge de Lamport :

```java
public synchronized long tic() {                 // chaque événement : +1
    return ++valeur;
}
public synchronized long recevoir(long recue) {  // message reçu : on se met
    valeur = Math.max(valeur, recue) + 1;        // à jour, puis +1
    return valeur;
}
```

> Le **moniteur** reçoit tous les événements par Kafka et les trie par ce compteur : il retrouve le bon ordre et voit tout de suite si deux philosophes mangent avec la même fourchette.

---

<!-- _header: Partie 2 · Superviseur naïf -->

# Un arbitre trop naïf

Le superviseur répond à « cette fourchette est libre ? » et la donne, **sans rien vérifier d'autre**.

| Ce qui peut mal tourner | Pourquoi |
|---|---|
| Tout le monde est bloqué | chacun a pris sa fourchette gauche et attend la droite |
| Une fourchette donnée deux fois | un autre l'a prise entre « libre ? » et « je la prends » |
| On rend la fourchette d'un autre | l'arbitre ne vérifie pas qui la rend |
| Un philosophe ne mange jamais | pas de file d'attente : le plus rapide gagne toujours |

> Chaque problème est **provoqué exprès** par un test automatique (`TableNaiveTest`).

---

<!-- _class: deux avant-apres -->
<!-- _header: Parties 3.1 et 3.2 · Superviseur -->

# Les deux fourchettes d'un coup

Personne ne garde une fourchette en attendant l'autre : **plus d'interblocage**.

> ### 3.1 · Sans verrou ✗
> Deux demandes en même temps peuvent **toutes les deux** voir la fourchette libre, et la prendre.
>
> **1 conflit** en 45 s

> ### 3.2 · Avec verrou ✓
> Les demandes passent **une par une** : chacune vérifie, puis réserve.
>
> **0 conflit**

```java
public boolean demander(int p) {
    verrou.lock();                       // un seul à la fois…
    try { return super.demander(p); }    // …vérifie et réserve
    finally { verrou.unlock(); }         // puis laisse sa place
}
```

---

<!-- _class: etapes -->
<!-- _header: Partie 3.3 · Jetons -->

# Plus d'arbitre : des jetons

Chaque fourchette a **un jeton**, comme un ticket. Pour manger, il faut **deux jetons** : celui de sa fourchette Fi, et un autre tiré au hasard.

1. **J'ai faim.** J'envoie ma demande à tout le monde, avec mon compteur de Lamport.
2. **Tout le monde range.** Les demandes vont dans la même file, de la plus ancienne à la plus récente.
3. **Un jeton libre part** vers la plus ancienne demande qui en a besoin.
4. **J'ai mes deux jetons.** Je mange, puis je préviens tout le monde.

> Tout le monde voit **la même file d'attente** : personne ne bloque personne, et chacun finit par manger. Un message perdu est renvoyé, un message en double est ignoré.

---

<!-- _class: petit-code -->
<!-- _header: Partie 3.3 · Le code -->

# À qui donner un jeton ?

En clair : un jeton libre va toujours à **la plus ancienne demande** qui en a besoin.

```java
private void servir() {                          // après chaque message
    for (int f : List.copyOf(jetons)) {          // pour chaque jeton que j'ai
        if (mange && maDemande.fourchettes().contains(f))
            continue;                            // je mange avec : je le garde
        for (Demande d : file) {                 // la file, plus ancienne d'abord
            if (d.fourchettes().contains(f)) {   // 1re demande qui en a besoin…
                if (d.philosophe() != id) {      // …si ce n'est pas la mienne
                    jetons.remove(f);            // je lui donne le jeton
                    versions[f]++;
                    envoi.jeton(d.philosophe(),
                                new Jeton(f, versions[f], id, horloge.tic()));
                }
                break;
            }
        }
    }
}
```

---

<!-- _header: Partie 3.4 · ZooKeeper -->

# ZooKeeper fait le travail pour nous

**ZooKeeper** est un service qui gère des **verrous partagés** entre plusieurs programmes : ici, un verrou par fourchette.

```java
List<Integer> triees = fourchettes.stream().sorted().toList();
InterProcessMultiLock deuxVerrous = new InterProcessMultiLock(client,
        triees.stream().map(f -> CHEMIN + f).toList());
deuxVerrous.acquire();      // attend d'avoir les deux verrous
```

- Toujours pris dans **l'ordre croissant** : pas d'attente en cercle, donc pas d'interblocage
- Chaque verrou a sa **file d'attente** : premier arrivé, premier servi
- Un philosophe qui plante **perd ses verrous** automatiquement

---

<!-- _header: Parties 3.3 et 3.4 · Comparaison -->

# Jetons ou ZooKeeper ?

| Critère | Jetons (3.3) | ZooKeeper (3.4) |
|---|---|---|
| Code à écrire | environ 420 lignes | environ 90 lignes |
| Serveur en plus | aucun | ZooKeeper |
| Repas en 45 s | 88 | 82 |
| Messages par repas | 11, et plus avec plus de philosophes | quelques-uns, quel que soit le nombre |
| Si un philosophe plante | ses fourchettes restent bloquées | ses verrous sont libérés |

> **Notre avis** : même vitesse. ZooKeeper est plus simple et plus robuste, mais c'est un serveur de plus. Les jetons n'ont besoin de personne, mais il faut tout concevoir et tester soi-même.

---

<!-- _header: Partie 4 · Tests -->

# Comment on sait que ça marche

**55 tests automatiques**, tous réussis :

| Type | Ce qu'on vérifie |
|---|---|
| Unitaires | chaque pièce seule : horloge, philosophe, jetons, superviseur |
| Intégration | les services ensemble : REST, Kafka, 5 philosophes en vrai réseau |
| Concurrence | beaucoup de demandes en même temps (5 philosophes × 200 repas) |
| Pannes | messages en retard, philosophe injoignable, programme arrêté |

| Partie (45 s en vrai) | 1 | 2 | 3.1 | 3.2 | 3.3 | 3.4 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| Conflits | 0 | 0 | **1** | 0 | 0 | 0 |

> Le seul conflit est en 3.1 : c'est justement le défaut qu'il fallait montrer.

---

<!-- _header: Partie 5 · Maître–ouvrier -->

# Un maître et des ouvriers

Sur un très grand graphe, le **maître** découpe le travail en morceaux et chaque **ouvrier** (un autre philosophe) calcule le sien.

```java
for (int essai = 0; essai < choisis.size(); essai++) {  // ouvrier après ouvrier
    String ouvrier = choisis.get((numero + essai) % choisis.size());
    try { … return resultat; }           // il calcule et répond
    catch (RestClientException e) { … }  // pas de réponse à temps
    relances.incrementAndGet();          // on essaie le suivant
}
return tache.calculer();                 // personne : le maître le fait
```

> **Surprise** : c'est 40 à 65 fois **plus lent** que tout calculer sur un seul ordinateur, car envoyer les données coûte bien plus cher que le calcul.

---

<!-- _class: etapes -->
<!-- _header: Partie 6 · DevOps -->

# Du code au cluster, automatiquement

À chaque **git push**, GitHub Actions enchaîne tout seul :

1. **Tests** Les 55 tests tournent.
2. **Images** 3 images Docker sont construites.
3. **Kubernetes** Le dîner est déployé.
4. **Vérification** Le moniteur doit compter « 0 conflit ».

- **Docker** : chaque service dans un conteneur, `docker compose` lance tout le dîner
- **Kafka** : les philosophes envoient leurs événements au moniteur sans l'attendre
- **Kubernetes** : lance, numérote (philosophe-0 … philosophe-4) et redémarre les services
- **Supervision** : tableau de bord, sondes de santé, journaux de chaque service
- **Pannes** : messages renvoyés, tâches relancées, événements gardés par Kafka

---

<!-- _header: Démo -->

# En direct

```bash
# 1. Tout lancer : Kafka, ZooKeeper et les services (partie 3.3)
./lancer.sh 3.3
# 2. Voir les jetons et la file d'attente de P0
curl localhost:8100/jetons/etat
# 3. Lancer un calcul maître–ouvrier sur un grand graphe
curl -X POST "localhost:8100/maitre/degres?noeuds=100000&arcs=500000&ouvriers=4"
# 4. Tout arrêter
./arreter.sh
```

> Le tableau de bord est sur **localhost:8080** : l'état de chaque philosophe, ses repas, et les conflits en rouge.

---

<!-- _class: titre -->
<!-- _paginate: false -->

![bg right:40% 70%](images-diaporama/table-ronde.svg)

# Merci !

- **6 façons** de faire manger les philosophes, de l'arbitre naïf à ZooKeeper
- Le moniteur et **55 tests** montrent les conflits… et leur absence
- Limites : un jeton est perdu si son philosophe plante ; un seul serveur Kafka et ZooKeeper

## Des questions ?
