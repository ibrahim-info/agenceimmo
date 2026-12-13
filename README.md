# AgenceImmo — SweetSpace

Plateforme web de gestion d'une agence immobilière, réalisée dans le cadre d'un projet universitaire JEE.

Elle comprend :
- un **front-office** pour les clients, à l'image de l'agence **SweetSpace** : page d'accueil, présentation, contact, catalogue des biens, inscription et espace personnel ;
- un **back-office** pour les agents et les administrateurs : gestion des biens, des propriétaires et des utilisateurs.

## Technologies

| Partie | Outils |
|---|---|
| Backend | Java 21, Spring Boot 4, Maven, Spring Data JPA / Hibernate, Spring Security (JWT dans un cookie), Bean Validation, Lombok |
| Base de données | MySQL 8.4 (via Docker) |
| Frontend | React 19, Vite 8, React Router |

## Architecture

Application monolithique avec une architecture orientée services, sans microservices.
Le backend est découpé par fonctionnalité, et chaque fonctionnalité suit la même organisation :

```
src/main/java/tn/com/agenceimmo/
├── auth/            connexion, inscription, déconnexion
├── utilisateur/     comptes (Client, Agent, Administrateur) et profil
├── bien/            biens immobiliers et catalogue public
├── proprietaire/    propriétaires des biens
├── contrat/         contrats de vente et de location
├── paiement/        échéances de loyer, paiements (loyers et ventes), reçus, suivi
├── commun/          entité auditable, pagination, numérotation, gestion des erreurs
├── security/        JWT, filtre d'authentification, règles d'accès
└── configuration/   CORS, JPA
    (chaque module : entity / repository / service / controller / dto)
```

```
frontend/src/
├── frontoffice/     pages client (accueil, catalogue, détail, connexion, espace client, contrats)
├── backoffice/      pages pro (dashboard, biens, propriétaires, clients, contrats, utilisateurs)
├── components/      composants partagés
├── contexts/        contexte d'authentification
├── routes/          routeur et routes protégées par connexion / rôle
├── services/        appels à l'API REST
└── utils/           formatage, formulaires, hooks
```

## Fonctionnalités

| Fonctionnalité | État |
|---|---|
| Authentification (client et espace pro), inscription client | ✅ Fait |
| Gestion des utilisateurs : agents, admins, activation / désactivation | ✅ Fait |
| Profil de chaque utilisateur (identité, changement de son mot de passe) ; réinitialisation du mot de passe par l'administrateur | ✅ Fait |
| Gestion des biens : CRUD, statut, photos (par URL ou envoyées depuis l'ordinateur), référence automatique | ✅ Fait |
| Recherche de biens et catalogue public (filtres, pagination) | ✅ Fait |
| Gestion des propriétaires : CRUD, activation, classement | ✅ Fait |
| Dashboard (répartition des biens) | ✅ Fait |
| Gestion des clients (back-office) | ⏳ À venir |
| Gestion des visites : demande par le client, confirmation ou refus, planification sans conflit d'horaires, clôture avec compte rendu, annulation | ✅ Fait |
| Gestion des contrats de vente et de location : brouillon, signature, fin, résiliation, statut du bien | ✅ Fait |
| Paiements : échéancier des loyers, retards calculés chaque nuit, paiement du prix des ventes, paiements partiels avec reçu imprimable, correction par l'administrateur, impayés, indicateurs, journal et export CSV | ✅ Fait |

### Rôles

- **CLIENT** : consulte le catalogue, demande des visites et les suit, gère son profil, consulte ses contrats signés, ses paiements et leurs reçus.
- **AGENT** : gère les biens, les propriétaires, ses visites (et les demandes en attente), les contrats et l'enregistrement des paiements (loyers et ventes). Il tient aussi le rôle de comptable du cahier des charges.
- **DIRECTEUR** : consulte tout l'espace pro (biens, propriétaires, clients, visites, contrats, paiements, utilisateurs) en lecture seule.
- **ADMIN** : a les mêmes droits que l'agent sur toutes les visites, en désignant l'agent qui les accompagne. Il gère en plus les utilisateurs, et est le seul à pouvoir supprimer des biens ou des propriétaires et à corriger un paiement. Il n'établit pas de contrat.

## API REST

URL de base : `http://localhost:8081/api`

| Préfixe | Accès | Description |
|---|---|---|
| `/auth` | public | `client/login`, `pro/login`, `client/inscription`, `moi`, `logout` |
| `/catalogue` | public (GET) | liste filtrée des biens, villes, détail d'un bien |
| `/photos/{nom}` | public (GET) | photos envoyées depuis un ordinateur |
| `/profil` | tout utilisateur connecté | consulter et modifier son profil, changer son mot de passe (`/profil/mot-de-passe`) |
| `/mon-espace/visites` | CLIENT | ses visites, demande, modification d'une demande, annulation |
| `/mon-espace/contrats` | CLIENT | ses contrats signés, détail, échéancier, paiements d'une vente |
| `/biens` | AGENT, ADMIN | CRUD, statut, photos par URL ou par fichier (`/{id}/photos/fichier`, multipart, 5 Mo maximum), répartition |
| `/proprietaires` | AGENT, ADMIN | CRUD, biens d'un propriétaire, activation, classement |
| `/clients` | AGENT, ADMIN | liste des clients, recherche `q` |
| `/visites` | AGENT, ADMIN | liste filtrable, `planning`, `agenda`, historique d'un bien (`/bien/{id}`), `statistiques`, planification, reprogrammation, `confirmation` et `refus` d'une demande, `cloture`, `annulation`, `commentaire`, suppression |
| `/contrats` | AGENT, ADMIN | recherche, création et modification des brouillons (AGENT seulement, au nom de l'agent connecté), suppression des brouillons, `activation`, `terminaison`, `resiliation`, échéancier (`/{id}/echeances`) |
| `/paiements` | AGENT, ADMIN | échéances filtrables, `impayes`, `prochaines`, `statistiques`, `journal` et `journal/export` (CSV), détail d'une échéance, `/{id}/encaissements` (paiement total ou partiel d'un loyer) |
| `/contrats/{id}/paiements-vente` | AGENT, ADMIN | paiement du prix d'une vente signée : situation et enregistrement |
| `/encaissements/{id}` | AGENT, ADMIN (correction : ADMIN) | `recu`, correction d'un paiement avec motif (`PUT`) |
| `/mon-espace/paiements` | CLIENT | ses paiements et leurs reçus (`/{id}/recu`) |
| `/utilisateurs` | ADMIN | gestion des comptes agents et administrateurs, réinitialisation d'un mot de passe à `12345678` |

## Installation et lancement

Le projet a été vérifié dans cette configuration le 13/12/2026 :
- le backend compile ;
- les 52 tests passent ;
- le build du frontend réussit.

### Prérequis

| Outil | Version | Vérification |
|---|---|---|
| Java (JDK) | 21 | `java -version` |
| Docker + Docker Compose | Compose v2 ou plus récent | `docker compose version` |
| Node.js | 20.19+ ou 22.12+ (exigé par Vite 8) | `node -v` |
| npm | fourni avec Node.js | `npm -v` |

Maven n'a pas besoin d'être installé, car le wrapper `./mvnw` est fourni.
Sous Windows, utilisez `mvnw.cmd` à la place de `./mvnw`.

Le projet utilise les ports suivants, qui doivent être libres :

| Port | Service |
|---|---|
| 3307 | MySQL (Docker) |
| 8081 | Backend |
| 5173 | Frontend |

### 1. Fichier `.env`

Créez un fichier `.env` à la racine du projet. Il est ignoré par git et ne doit jamais être commité.

```env
# Base de données (lues par docker-compose ET par le backend)
DB_ROOT_PASSWORD=motdepasse_root
DB_USERNAME=agence_user
DB_PASSWORD=motdepasse_agence

# Clé de signature des jetons de connexion : au moins 32 caractères
JWT_SECRET=une_chaine_secrete_d_au_moins_32_caracteres

# Premier administrateur, créé automatiquement au démarrage s'il n'en existe aucun
ADMIN_EMAIL=admin@agenceimmo.tn
ADMIN_PASSWORD=motdepasse_admin
```

Comportement du backend selon ces variables :
- **`JWT_SECRET`**
  - absent : une clé aléatoire est générée, et toutes les sessions sont perdues à chaque redémarrage ;
  - de moins de 32 caractères : le backend refuse de démarrer.
- **`ADMIN_EMAIL` / `ADMIN_PASSWORD`**
  - absents, alors qu'aucun administrateur n'existe : aucun compte admin n'est créé, et un avertissement s'affiche dans les logs ;
  - si un administrateur existe déjà, ces variables sont ignorées.
- **`DB_USERNAME` / `DB_PASSWORD`**
  - absents : le backend utilise par défaut `agence_user` et `agence_password`.

### Démarrage en une commande (Linux / macOS)

Une fois le `.env` créé et `npm install` lancé dans `frontend/`, le script `demarrer.sh` remplace les étapes 2 à 4 :

```bash
./demarrer.sh
```

- Il libère d'abord les ports 8081 (backend) et 5173 (frontend) en arrêtant l'ancienne instance qui les occupe encore.
- Il démarre ensuite la base de données, le backend puis le frontend.
- `Ctrl+C` arrête le frontend et le backend ; la base de données continue de tourner.

### 2. Démarrer la base de données

À la racine du projet :

```bash
docker compose up -d
docker compose ps        # attendre l'état "healthy"
```

- Docker Compose lit automatiquement le fichier `.env`.
- MySQL est accessible sur `localhost:3307`, base `agence_immobiliere`.
- Les données sont conservées dans le volume `mysql_data`.
- Hibernate crée et met à jour les tables au démarrage du backend (`ddl-auto=update`), mais il ne modifie ni la liste d'un ENUM ni une colonne obligatoire existante.
- **Base créée avant le 13/12/2026** : appliquez donc une fois ces migrations, dans cet ordre et avant de démarrer le nouveau backend :
  ```bash
  docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
      < database/migrations/2026-12-13-visites-demandes.sql
  docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
      < database/migrations/2026-12-13-paiements-ventes.sql
  ```

> Les identifiants de la base sont fixés à sa **première** création.
> Pour changer `DB_USERNAME` ou `DB_PASSWORD` ensuite, il faut recréer le volume avec `docker compose down -v`, ce qui **supprime toutes les données**.

### 3. Lancer le backend

Le backend ne lit pas le fichier `.env` lui-même : il faut charger les variables dans le terminal avant de le lancer.

**Linux / macOS (bash, zsh)**

```bash
set -a && source .env && set +a
./mvnw spring-boot:run
```

**IDE (IntelliJ, Eclipse…)**

Lancez la classe `AgenceImmoApplication`.
Renseignez les variables du `.env` dans la configuration d'exécution (*Run Configuration → Environment variables*).

L'API est disponible sur `http://localhost:8081/api`.
Pour vérifier qu'elle répond : `curl http://localhost:8081/api/catalogue` renvoie une page de biens, vide au départ.

**Données de démonstration** (facultatif) : lancez une fois le backend (il crée les tables), puis :
```bash
./database/demo/charger-demo.sh
```
Le script copie 14 photos dans `uploads/photos/` et ajoute 14 biens fictifs (références `DEMO-2026-0001` à `0014`), puis l'activité de l'agence : 5 propriétaires, 5 clients, 8 visites, 5 contrats, les échéances des locations et 17 paiements avec leurs reçus. Il peut être relancé sans créer de doublons.

Comptes de démonstration, tous avec le mot de passe `demo2026` :

| Espace | Rôle | Email |
|---|---|---|
| Pro | Agent | `agent@sweetspace.test` |
| Pro | Directeur (lecture seule) | `directeur@sweetspace.test` |
| Pro | Administrateur | `admin@sweetspace.test` |
| Client | Clients | `amira@client.test`, `youssef@client.test`, `mariem@client.test`, `karim@client.test`, `salma@client.test` |

L'identité affichée sur le site public (nom, adresse, téléphones, email, réseaux sociaux, Journée de l'Immobilier) se règle dans `frontend/src/utils/agence.js`.

Les photos envoyées depuis un ordinateur sont enregistrées dans `uploads/photos/`, relatif au dossier de lancement du backend (propriété `app.photos.dossier`). Ce dossier est ignoré par git.

### 4. Lancer le frontend

Dans un second terminal :

```bash
cd frontend
npm install      # la première fois seulement
npm run dev
```

| Adresse | Pour qui | Connexion |
|---|---|---|
| `http://localhost:5173/` | Clients | inscription libre, depuis `/inscription` |
| `http://localhost:5173/espace-pro/connexion` | Agents et administrateurs | avec `ADMIN_EMAIL` / `ADMIN_PASSWORD` |

Une fois connecté, l'administrateur crée les comptes des agents depuis la page **Utilisateurs**.

Par défaut, le frontend appelle `http://localhost:8081/api`.
Pour utiliser une autre URL, créez `frontend/.env.local` contenant `VITE_API_URL=...`.
Si le frontend est servi sur une autre origine que `http://localhost:5173`, il faut aussi l'autoriser côté backend avec la propriété `app.cors.origines`.

Pour un build de production : `npm run build`. Le résultat se trouve dans `frontend/dist/`.

### Arrêter le projet

- Backend et frontend : `Ctrl+C` dans leur terminal.
- Base de données : `docker compose stop`, ou `docker compose down` pour supprimer le conteneur. Les données sont conservées dans tous les cas.

## Tests

Les tests sont des tests d'API (`@SpringBootTest` + MockMvc) :

| Classe | Tests |
|---|---|
| `AuthApiTest` | 11 |
| `BienApiTest` | 10 |
| `ProprietaireApiTest` | 4 |
| `ContratApiTest` | 11 |
| `VisiteApiTest` | 10 |
| `PaiementApiTest` | 5 |
| `AgenceImmoApplicationTests` (chargement du contexte) | 1 |
| **Total** | **52** |

Ils utilisent la **vraie base MySQL**. Chaque test est annulé à la fin (rollback), donc aucune donnée ne reste en base.
La base doit être démarrée et les variables d'environnement chargées :

```bash
docker compose up -d
set -a && source .env && set +a
./mvnw test
```

Résultat attendu : `Tests run: 52, Failures: 0, Errors: 0` et `BUILD SUCCESS`.

## Problèmes fréquents

| Symptôme | Cause probable |
|---|---|
| `Communications link failure` au démarrage du backend | MySQL n'est pas démarré, ou n'est pas encore `healthy` |
| `Access denied for user` | les variables du `.env` ne sont pas chargées dans le terminal, ou elles diffèrent de celles utilisées à la création du volume |
| `JWT_SECRET doit contenir au moins 32 caractères` | `JWT_SECRET` est trop court |
| Impossible de se connecter à l'espace pro | aucun administrateur n'a été créé : renseigner `ADMIN_EMAIL` / `ADMIN_PASSWORD`, puis redémarrer le backend |
| Erreur CORS dans le navigateur | le frontend n'est pas servi sur `http://localhost:5173` |
| `Port 8081 / 3307 already in use` | une autre application utilise déjà ce port |
