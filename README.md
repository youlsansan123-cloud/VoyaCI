# VoyaCI — Gestion d'une agence de voyages distribuée (Projet Java n° 14)

Projet réalisé en binôme par **YEO Nangbele Ivan** et **YOUL Sansan Fulgence** — ESATIC, Master 1 SIGL, 2026-2027.
Enseignant : Dr KONAN Hyacinthe.

## Contenu

```
src/ci/esatic/agence/commun     modèle partagé (Vol, Reservation, PlanDeVol, Protocole…)
src/ci/esatic/agence/serveur    serveur concurrent d'agence, services, réseau inter-agences, optimiseur
src/ci/esatic/agence/serveur/donnees   couche DAO : DepotJdbc (JDBC/SQLite) et DepotFichier (repli)
src/ci/esatic/agence/client     poste client Swing (plan de cabine Java2D, plans de vol, planification…)
tests/                          tests d'intégration (25 scénarios) et générateur de captures d'écran
lib/                            pilote JDBC à déposer ici (voir ci-dessous)
```

## Prérequis

- JDK 17 ou plus récent (testé avec OpenJDK 21).
- Pilote JDBC SQLite : télécharger `sqlite-jdbc-3.46.x.jar` (Maven Central, groupe `org.xerial`)
  et le placer dans `lib/`. Sans ce fichier, le serveur démarre quand même en **mode dégradé**
  avec un stockage par fichier sérialisé (`donnees/agence-xxx.dat`) et l'indique dans son journal.

## Compilation

Windows :
```
compiler.bat
```
Linux / macOS :
```
./compiler.sh
```

## Exécution

1. Démarrer les trois serveurs d'agences (une fenêtre de supervision s'ouvre pour chacun) :
   `lancer-serveurs.bat` (ou `./lancer-serveurs.sh`)
2. Démarrer un ou plusieurs postes clients : `lancer-client.bat` (ou `./lancer-client.sh`)

| Agence | Port | Rôle |
|---|---|---|
| Agence Plateau (PLT) | 5001 | coordinatrice (plans de vol, planification) |
| Agence Cocody (COC) | 5002 | |
| Agence Yamoussoukro (YAM) | 5003 | |

## Comptes de démonstration

| Rôle | Identifiant | Mot de passe |
|---|---|---|
| Personnel | agent.plateau, agent.cocody, agent.yamoussoukro | agent123 |
| Client | kouame.yao, awa.diallo | client123 |
| Pilote | pil.kone, pil.assi, pil.ouattara, pil.kouadio (CDB) ; pil.bamba, pil.diby, pil.yao, pil.coulibaly, pil.tanoh, pil.konan (OPL) | pilote123 |

## Tests

Windows : `tester.bat` — ou :
```
java -cp "classes;classes-tests;lib/*" ci.esatic.agence.tests.TestsIntegration donnees-tests
```
Résultat attendu : `Bilan : 25 réussis, 0 échoués` (la ligne « Persistance utilisée » indique JDBC si le pilote SQLite est dans `lib/`).

## Documentation

- `docs/rapport-projet-14.pdf` : rapport complet (84 pages, UML, captures)
- `captures/` : captures d'écran de l'application
- `uml/` : sources PlantUML des diagrammes

## Équipe

- YEO Nangbele Ivan — [@roiblanc](https://github.com/roiblanc)
- YOUL Sansan Fulgence — [@youlsansan123-cloud](https://github.com/youlsansan123-cloud)
