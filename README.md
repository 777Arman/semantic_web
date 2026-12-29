# semantic_web — Knowledge Graph de Shaniapedia

Construction d'un graphe de connaissances à partir du wiki [Shaniapedia](https://shania-twain.fandom.com/),
en Java avec Apache Jena et Fuseki. Projet du cours de
[Web sémantique](https://www.emse.fr/~zimmermann/Teaching/SemWeb/Project/).

## Prérequis

- JDK 25 (version demandée dans `pom.xml`), avec `JAVA_HOME` renseigné
- Windows PowerShell (les scripts de `scripts\` sont en PowerShell)
- Ni Maven ni Fuseki à installer : `mvnw.cmd` télécharge Maven, `scripts\setup.ps1` télécharge Fuseki

## Lancer le projet

Depuis la racine du dépôt :

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'   # à adapter

# 1. Une seule fois : télécharger Fuseki dans tools\
powershell -ExecutionPolicy Bypass -File scripts\setup.ps1

# 2. Construire le KG (output\*.ttl)
.\mvnw.cmd compile exec:java

# 3. Démarrer Fuseki (terminal dédié), interface sur http://localhost:3030
powershell -ExecutionPolicy Bypass -File scripts\fuseki.ps1

# 4. Charger le KG dans Fuseki (remplace le contenu existant)
.\mvnw.cmd compile exec:java "-Dexec.mainClass=semweb.semantic.Load"

# 5. Démarrer le serveur web (terminal dédié)
.\mvnw.cmd compile exec:java "-Dexec.mainClass=semweb.server.Server"
```

Essayer ensuite <http://localhost:8080/resource/Up!_(song)> dans un navigateur, ou :

```powershell
curl.exe -H "Accept: text/turtle" "http://localhost:8080/resource/Up!_(song)"
curl.exe -H "Accept: text/csv" --data-urlencode "query@queries\relations-of-entity.rq" http://localhost:3030/kg/sparql
```

Tests : `.\mvnw.cmd test`.
Exécuter une requête sans Fuseki :
`.\mvnw.cmd compile exec:java "-Dexec.mainClass=semweb.semantic.Query" "-Dexec.args=queries\classes-of-entity.rq"`.

Les réponses de l'API du wiki sont mises en cache dans `data\cache\` : supprimer ce dossier pour
retélécharger le wiki.

## Organisation

| Chemin | Contenu |
|---|---|
| `src\main\java\semweb\wiki` | Client de l'API MediaWiki, lecture des templates |
| `src\main\java\semweb\map` | Transformation infobox → RDF |
| `src\main\java\semweb\semantic` | Matérialisation, chargement dans Fuseki, requêtes |
| `src\main\java\semweb\server` | Prototype d'interface Linked Data |
| `ontology` | Notre ontologie et une copie de schema.org |
| `queries` | Requêtes SPARQL de l'étape 4 |
| `output` | KG généré en Turtle |
| `fuseki` | Configuration du serveur |

## Conventions

| Élément | URI |
|---|---|
| Entité | `http://localhost:8080/resource/Up!_(song)` |
| Page qui la décrit | `http://localhost:8080/page/Up!_(song)` |
| Terme de l'ontologie (`sw:`) | `http://localhost:8080/ontology/Single` |
| Genre musical | `http://localhost:8080/resource/genre/Country_pop` |
| Entité d'un autre wiki | `http://localhost:8080/resource/blackpink/…`, `…/resource/aya/…` |

Comme dans un titre MediaWiki, les espaces deviennent `_` ; les autres caractères spéciaux sont
encodés en pourcent.

- **Vocabulaire** : `https://schema.org/`, complété par `sw:` quand schema.org n'a pas le terme.
- **Entité sans page** (musicien, studio, label…) : créée avec son type et son libellé.
- **Liens** : lien entre pages du wiki → `schema:mentions` ; page d'origine → `schema:sameAs` ;
  liens externes → `schema:relatedLink`. `owl:sameAs` est réservé aux équivalences avec d'autres KG.
- **Valeurs** : dates en `xsd:date` ou `xsd:gYear`, durées en `xsd:duration`. Une date mal écrite dans
  le wiki (`October 23, 20011`) reste une chaîne, pour que la validation SHACL la signale.
- **Artiste** : les infobox de chansons ne le donnent pas ; il est déduit de la première phrase, avec
  Shania Twain par défaut.

### Exemple

Extrait de la description générée pour la chanson *Up!* :

```turtle
<http://localhost:8080/resource/Up!_(song)>
        a                     sw:Single ;
        rdfs:label            "Up!"@en ;
        schema:byArtist       res:Shania_Twain ;
        sw:songwriter         res:Mutt_Lange , res:Shania_Twain ;
        schema:inAlbum        <http://localhost:8080/resource/Up!_(album)> ;
        schema:datePublished  "2003-01-06"^^xsd:date ;
        schema:duration       "PT2M53S"^^xsd:duration ;
        schema:genre          <http://localhost:8080/resource/genre/Country_pop> ;
        schema:sameAs         <https://shania-twain.fandom.com/wiki/Up!_(song)> .
```

### Faits implicites

`output\inferred.ttl` contient les triplets déduits (sous-classes, sous-propriétés, propriétés
inverses), chargés avec le reste : une requête SPARQL ordinaire les voit. Les `owl:sameAs` sont
traités dans les requêtes (voir `queries\`).

## Reste à faire

- [ ] **Autres wikis** : écrire `BlackpinkMapping` et `AyaMapping` sur le modèle de
      `ShaniapediaMapping`, puis les appeler dans `Main` :
      `extract(Wiki.BLACKPINK, BlackpinkMapping.create());`. Les paramètres d'infobox non traduits
      sont affichés à la fin de l'extraction.
- [ ] **Interface Linked Data** (compléter `Server`) : redirection 303 vers `/page` et `/data`, URI
      de l'ontologie (`/ontology/…`), illustration, description courte, libellés à la place des URI.
- [ ] **MusicBrainz et Wikidata** : `owl:sameAs`, listes de pistes (`schema:track`), libellés
      multilingues. Tout fichier `.ttl` placé dans `output\` est pris en compte.
- [ ] **SHACL** : une forme au moins par classe, dans `shapes\`, et un rapport de validation.
- [ ] **Livraison** : rapport, `AI-USAGE.md` à compléter, e-mail avec le lien du dépôt.

## Limites connues

- Les erreurs du wiki que le code ne corrige pas sont conservées (par exemple le pays `United` de
  *Trading Paint* ou le label `UMeWalt Disney`).
- Les variantes de noms sont fusionnées à partir d'une liste écrite à la main (`synonyms` dans
  `ShaniapediaMapping`).
- Les URI utilisent `localhost:8080` (voir `Kg.BASE`).
