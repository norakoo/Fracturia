# Fracturia

Mod Minecraft créé par Norako_ : exploration dimensionnelle, progression RPG et affrontements contre les neuf Exécuteurs Célestes.


## Versions

| Élément | Version |
| --- | --- |
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.4+26.3 |
| Fabric Loom | 1.20.2 |
| Gradle | 9.9.4 (wrapper) |
| Java | 25 |

Depuis Minecraft 26.1, le jeu n'est plus obfusqué : le code utilise directement les noms officiels de Mojang, sans remapping.

## Commandes

```sh
./gradlew build        # compile le mod et lance les tests -> build/libs/fracturia-<version>.jar
./gradlew runClient    # lance Minecraft avec le mod
./gradlew runServer    # lance un serveur de développement
./gradlew test         # lance seulement les tests
```

Dans IntelliJ IDEA (2025.3 ou plus récent), ouvrir le dossier comme projet Gradle avec un JDK 25.

## Organisation du code

```
src/main/java/com/norako/fracturia/          code commun (serveur + client)
  Fracturia.java       point d'entrée
  dimension/<nom>/     tout ce qui est propre à une dimension : block/, item/, entity/, et ses mécaniques
                       (exemple : dimension/sift/ritual, dimension/sift/portal)
  registry/            enregistrements, avec une section par dimension : blocs, objets, entités, sons...
  command/             commandes /fracturia
  network/             réseau, payload/ = les paquets
  lore/                canon : Exécuteurs Célestes, dimensions
  progression/         progression du joueur
  advancement/         compteurs des avancements
  dimension/<nom>/entity/<entité>/   un dossier par entité (exemple : dimension/sift/entity/warden)
  entity/              commun à toutes les dimensions : boss/, projectile/
  corruption/          ability/ capacités, revival/ résurrection, variant/ format des JSON
  mixin/<catégorie>/   modifications de Minecraft

src/client/java/com/norako/fracturia/client/ code client seulement
  FracturiaClient.java point d'entrée client
  dimension/<nom>/     affichage propre à une dimension : entity/<entité>/, hud/
  config/              réglages du joueur
  progression/         copie client de la progression
  entity/              rendu commun des créatures : boss/, corruption/
  hud/                 affichage en jeu, bossbar/ barres de boss, toast/ notifications
  screen/<écran>/      un dossier par écran : title, pause, options, death, container...
  ui/                  outils communs : widget/, text/, theme/, background/, effect/
  mixin/<catégorie>/   modifications de Minecraft

src/main/resources/
  assets/fracturia/textures/{block,item,entity}/<dimension>/   textures
  assets/fracturia/models/{block,item}/<dimension>/            modèles
  assets/fracturia/{blockstates,items}/                        à plat : Minecraft l'impose
  assets/fracturia/textures/entity/<dimension>/<entité>/       textures des entités
  assets/fracturia/textures/entity/corrupted/<mob>/            textures des corrompus
  data/fracturia/advancement/<dimension>/                      succès
  data/fracturia/fracturia/corruption/<mob>.json               réglages des corrompus
```

## Règles du projet

- Le lore officiel de Norako_ fait foi. Ce qui est « à préciser » n'est pas inventé dans le code : un créateur de dimension inconnu reste vide.
- Une dimension n'est jamais une entité (Arkonie ≠ Arkonia, Iridir ≠ Iridia, Stellaro ≠ Stellaria, Velie ≠ Velia, Zyphare ≠ Zyphia).
- Il existe exactement neuf Exécuteurs Célestes. Les tests de `LoreCanonTest` échouent si ce n'est plus le cas.
- Les systèmes communs (boss, corruption, progression, dimensions) sont écrits une fois et réutilisés par les dix versions.

## Jalons de la 1.0

- [x] J0 : fondations (ce squelette)
- [ ] J1 : systèmes communs (boss à phases, progression, corruption)
- [ ] J2 : refonte du Warden
- [ ] J3 : The Sift
- [ ] J4 : Arkonia et Arkonie
- [ ] J5 : finition 1.0
