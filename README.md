# ✈️ VoyaCI — Plateforme Distribuée de Gestion d'Agences Aériennes

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Next.js-15-000000?style=for-the-badge&logo=nextdotjs&logoColor=white" alt="Next.js 15" />
  <img src="https://img.shields.io/badge/React-19-20232A?style=for-the-badge&logo=react&logoColor=61DAFB" alt="React 19" />
  <img src="https://img.shields.io/badge/TypeScript-5.7-3178C6?style=for-the-badge&logo=typescript&logoColor=white" alt="TypeScript" />
  <img src="https://img.shields.io/badge/SQLite-JDBC-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="SQLite JDBC" />
  <img src="https://img.shields.io/badge/Tests-25%2F25%20Pass-2EA44F?style=for-the-badge" alt="25/25 Tests" />
  <a href="https://voya-ci-two.vercel.app"><img src="https://img.shields.io/badge/D%C3%A9mo_Live-Vercel-000000?style=for-the-badge&logo=vercel&logoColor=white" alt="Démo Live Vercel" /></a>
</p>

<p align="center">
  <strong>🚀 <a href="https://voya-ci-two.vercel.app">Tester la démo interactive en ligne (Vercel)</a></strong>
</p>

> **VoyaCI** est une plateforme distribuée de réservation aérienne, de gestion des plans de vol et d'optimisation des équipages reliant **trois agences interconnectées par sockets TCP** (Abidjan Plateau, Cocody et Yamoussoukro). Elle combine un **cœur distribué en Java pur** (zéro framework lourd), une **passerelle HTTP/REST**, une **interface Web Next.js/TypeScript** et un **client lourd Java Swing / Java2D**.

---

## ✨ Points forts techniques

- **Architecture distribuée 3 nœuds (TCP)** : trois serveurs d'agences autonomes (`PLT :5001` coordinatrice, `COC :5002`, `YAM :5003`) capables de relayer les réservations, consolider l'occupation des vols et rechercher des sièges à travers tout le réseau.
- **Gestion stricte de la concurrence** : verrouillage fin par siège empêchant toute double réservation — validé par un test de charge de **20 requêtes simultanées sur le même siège (1 succès, 19 refus en 27 ms)**.
- **Tolérance aux pannes & mode dégradé** : la coupure d'une agence marque automatiquement ses sièges « hors ligne » tout en permettant aux autres agences de continuer leurs opérations locales sans interruption.
- **Optimisation combinatoire des équipages** : affectation automatisée des pilotes (Commandants de bord & Officiers pilotes) tenant compte des indisponibilités consolidées sur les 3 agences (**13 vols / 10 pilotes planifiés en 19 ms, $\sigma = 7.64\text{ h}$**).
- **Double interface (Web + Desktop)** :
  - **Web (`web/`)** : SPA moderne en **Next.js 15, React 19, TypeScript & Tailwind CSS** (mode sombre, plan de cabine interactif, supervision réseau et simulation de pannes en direct) connectée via `PasserelleHttp` (API REST sur `:8080`).
  - **Desktop (`src/.../client`)** : client **Java Swing / Java2D** avec rendu vectoriel des cabines Airbus A320neo & A330-900.
- **Persistance hybride DAO** : base **SQLite via JDBC** avec bascule automatique sur stockage fichier sérialisé (`DepotFichier`) si le pilote est absent.
- **Contrôle d'accès par rôles (RBAC)** : permissions cloisonnées pour les rôles `Personnel`, `Client` et `Pilote`, avec ré-authentification obligatoire pour consulter les données personnelles des passagers.

---

## 🏗️ Architecture système

```mermaid
flowchart LR
    subgraph Clients["Interfaces Utilisateur"]
        WEB["Interface Web<br/>Next.js 15 · React 19 · TS<br/>(:3000)"]
        SWING["Client Desktop<br/>Java Swing · Java2D"]
    end

    GW["PasserelleHttp<br/>API REST Java<br/>(:8080)"]

    subgraph Reseau["Réseau Distribué Inter-Agences (Sockets TCP)"]
        PLT["Agence Plateau (PLT)<br/>Coordinatrice · :5001"]
        COC["Agence Cocody (COC)<br/>:5002"]
        YAM["Agence Yamoussoukro (YAM)<br/>:5003"]
        PLT <--> COC
        PLT <--> YAM
        COC <--> YAM
    end

    subgraph Data["Persistance DAO (JDBC / Repli Fichier)"]
        DB1[("SQLite PLT")]
        DB2[("SQLite COC")]
        DB3[("SQLite YAM")]
    end

    WEB -->|HTTP JSON| GW
    GW -->|TCP| PLT
    GW -->|TCP| COC
    GW -->|TCP| YAM
    SWING -->|TCP| PLT
    SWING -->|TCP| COC
    SWING -->|TCP| YAM
    PLT --> DB1
    COC --> DB2
    YAM --> DB3
```

---

## 🎬 Démo vidéo & Aperçu de l'application

> 📹 **Vidéo de démonstration HD (1280×720)** disponible dans [`captures/demo-voyaci.webm`](captures/demo-voyaci.webm) : connexion réseau, tableau de bord, recherche de vols, plan de cabine interactif, optimisation des pilotes et simulation de panne d'agence en direct.

### Interface Web (Next.js 15 · React 19 · TypeScript)

| Connexion & état temps réel du réseau TCP | Optimisation des équipages (Backtracking + Équité) |
| :---: | :---: |
| ![Connexion Web](captures/web_01_connexion.png) | ![Optimisation Web](captures/web_04_optimisation.png) |

| Supervision réseau & simulation de panne | Plan de cabine interactif (A320neo — Client Desktop) |
| :---: | :---: |
| ![Supervision panne Web](captures/web_05_supervision_panne.png) | ![Plan de cabine A320](captures/06_plan_cabine_a320.png) |

| Mode dégradé sur le plan de cabine | Moniteur serveur temps réel |
| :---: | :---: |
| ![Cabine mode dégradé](captures/29_cabine_mode_degrade.png) | ![Moniteur serveur](captures/01_moniteur_serveur.png) |

> Plus de captures disponibles dans [`captures/`](captures/) (Web + Desktop Swing) et l'ensemble des diagrammes UML (23 fichiers PlantUML) dans [`uml/`](uml/).

---

## 📊 Résultats des tests d'intégration

L'application est couverte par une suite automatisée de **25 scénarios d'intégration** (`TestsIntegration.java`) : **25 réussis, 0 échoué**.

| Catégorie | Scénarios clés validés | Métrique observée |
| :--- | :--- | :--- |
| **Authentification & RBAC** | Mot de passe erroné, cloisonnement `Agent` / `Client` / `Pilote`, accès passager protégé | 100 % conformes |
| **Concurrence** | 20 réservations simultanées du siège `1C` sur `VC501` | **1 succès / 19 refus en 27 ms** |
| **Réseau distribué** | Relais Cocody → Yamoussoukro, recherche distribuée de sièges Affaires | Consolidation 3 agences |
| **Optimisation équipages** | Affectation de 13 vols sur 10 pilotes + indisponibilités des 3 agences | **13/13 vols couverts en 19 ms** ($\sigma = 7.64\text{ h}$) |
| **Tolérance aux pannes** | Arrêt de l'agence Yamoussoukro en plein fonctionnement | 54 sièges « hors ligne », opérations locales intactes |

---

## 🚀 Démarrage rapide

### Prérequis
- **JDK 17+** (testé avec OpenJDK 21)
- **Node.js 18+** (uniquement pour l'interface Web Next.js)
- Le pilote `sqlite-jdbc-3.46.1.3.jar` est déjà présent dans `lib/` (sinon le serveur bascule automatiquement sur `DepotFichier`).

### 1. Compiler le backend Java
```bash
# Windows
compiler.bat

# Linux / macOS
./compiler.sh
```

### 2. Lancer l'interface Web (Next.js + Passerelle REST + 3 Agences)
```bash
# Installer les dépendances front (première fois)
cd web && npm install && cd ..

# Démarrer toute la stack (API :8080 + Web :3000)
# Windows
lancer-web.bat

# Linux / macOS
./lancer-web.sh
```
Puis ouvrir **http://localhost:3000**.

### 3. Lancer le client Desktop Java Swing
```bash
# Démarrer les 3 serveurs d'agences (ports 5001, 5002, 5003)
lancer-serveurs.bat   # ou ./lancer-serveurs.sh

# Démarrer un ou plusieurs postes clients Swing
lancer-client.bat     # ou ./lancer-client.sh
```

### 4. Exécuter les 25 tests d'intégration
```bash
# Windows
tester.bat

# Ou manuellement
java -cp "classes;classes-tests;lib/*" ci.esatic.agence.tests.TestsIntegration donnees-tests
```

---

## 🔑 Comptes de démonstration

| Rôle | Identifiant(s) | Mot de passe |
| :--- | :--- | :--- |
| **Personnel (Agent)** | `agent.plateau`, `agent.cocody`, `agent.yamoussoukro` | `agent123` |
| **Client** | `kouame.yao`, `awa.diallo` | `client123` |
| **Pilote (CDB)** | `pil.kone`, `pil.assi`, `pil.ouattara`, `pil.kouadio` | `pilote123` |
| **Pilote (OPL)** | `pil.bamba`, `pil.diby`, `pil.yao`, `pil.coulibaly`, `pil.tanoh`, `pil.konan` | `pilote123` |

---

## 📂 Structure du dépôt

```text
VoyaCI/
├── src/ci/esatic/agence/
│   ├── commun/           # Modèles métier, protocole TCP, DTO partagés
│   ├── serveur/          # ServeurAgence, réseau inter-agences, optimiseur, PasserelleHttp
│   │   └── donnees/      # Couche DAO : DepotJdbc (SQLite) & DepotFichier (repli)
│   └── client/           # Client lourd Swing & plan de cabine Java2D
├── web/                  # Interface Web Next.js 15 / React 19 / TypeScript / Tailwind
├── tests/                # Suite de 25 tests d'intégration & générateur de captures
├── uml/                  # 23 diagrammes PlantUML (CU, classes, séquences, déploiement)
├── captures/             # 29 captures d'écran de l'application
└── docs/                 # Rapport d'architecture complet (PDF, 84 pages)
```

---

## 👤 Auteurs & Contexte

Projet réalisé dans le cadre du Master 1 SIGL à l'**ESATIC** (sous la supervision du Dr KONAN Hyacinthe) :

- **YOUL Sansan Fulgence** — [@youlsansan123-cloud](https://github.com/youlsansan123-cloud)
- **YEO Nangbele Ivan** — [@roiblanc](https://github.com/roiblanc)
