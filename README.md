# Fracturia

Mod Minecraft créé par Norako_ : exploration dimensionnelle, progression RPG et affrontements contre les neuf Exécuteurs Célestes.

Document de design : https://claude.ai/artifact/3cm2Tb5ULuPGtnNKjds2am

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
src/main/java/com/norako/fracturia/
  Fracturia.java            point d'entrée commun
  lore/                     modèle du canon : Exécuteurs Célestes, dimensions
  registry/                 enregistrement des objets, blocs, onglets créatifs
src/client/java/.../client/ code client uniquement (rendu, écrans)
src/test/java/.../lore/     tests qui vérifient que le code respecte le canon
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
