# AgenceImmo — SweetSpace

Plateforme web de gestion d'une agence immobilière, réalisée dans le cadre d'un projet universitaire JEE.

Elle comprend :
- un **front-office** pour les clients, à l'image de l'agence **SweetSpace** : page d'accueil, présentation, contact, catalogue des biens, inscription et espace personnel ;
- un **back-office** pour les agents et les administrateurs : gestion des biens, des propriétaires, des clients, des visites, des contrats, des paiements et des utilisateurs.


## Technologies

| Partie | Outils |
|---|---|
| Backend | Java 21, Spring Boot 4, Maven, Spring Data JPA / Hibernate, Spring Security (JWT dans un cookie), Bean Validation, Lombok, springdoc (Swagger) |
| Base de données | MySQL 8.4 (via Docker) |
| Frontend | React 19, Vite 8, React Router |

## Architecture

Application monolithique avec une architecture orientée services, sans microservices.
Le backend est découpé par fonctionnalité, et chaque fonctionnalité suit la même organisation :

```
src/main/java/tn/com/agenceimmo/
├── auth/            connexion, inscription, déconnexion
├── utilisateur/     comptes (Client, Agent, Administrateur, Directeur), fiches clients et profil
├── bien/            biens immobiliers et catalogue public
├── proprietaire/    propriétaires des biens
├── contrat/         contrats de vente et de location
├── visite/          demandes, planning et comptes rendus des visites
├── tableaubord/     indicateurs et graphiques du tableau de bord
├── paiement/        échéances de loyer, paiements (loyers et ventes), reçus, suivi
├── actualite/       actualités et événements affichés sur la page d'accueil
├── commun/          entité auditable, pagination, numérotation, gestion des erreurs
├── security/        JWT, filtre d'authentification, règles d'accès
└── configuration/   CORS, JPA
    (chaque module : entity / repository / service / controller / dto)
```

```
frontend/src/
├── frontoffice/     pages client (accueil, catalogue, détail, connexion, espace client, contrats)
├── backoffice/      pages pro (dashboard, biens, propriétaires, clients, contrats, actualités, utilisateurs)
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
| Tableau de bord : indicateurs, répartition des biens, annonces et visites par mois | ✅ Fait |
| Actualités et événements : rédigés dans l'espace pro (brouillon ou publié), affichés sur la page d'accueil | ✅ Fait |
| Documentation de l'API : Swagger et collection Postman | ✅ Fait |
| Gestion des clients (back-office) : recherche, fiche avec visites et contrats, création, modification, suppression ou désactivation si le client a un historique | ✅ Fait |
| Gestion des visites : demande par le client, confirmation ou refus, planification sans conflit d'horaires, clôture avec compte rendu, annulation | ✅ Fait |
| Gestion des contrats de vente et de location : brouillon, signature, fin, résiliation, statut du bien | ✅ Fait |
| Paiements : échéancier des loyers, retards calculés chaque nuit, paiement du prix des ventes, paiements partiels avec reçu imprimable, correction par l'administrateur, impayés, indicateurs, journal et export CSV | ✅ Fait |

### Rôles

- **CLIENT** : consulte le catalogue, demande des visites et les suit, gère son profil, consulte ses contrats signés, ses paiements et leurs reçus.
- **AGENT** : gère les biens, les propriétaires, les clients (sans les supprimer ni les désactiver), ses visites (et les demandes en attente), les contrats et l'enregistrement des paiements (loyers et ventes). Il tient aussi le rôle de comptable.
- **DIRECTEUR** : consulte tout l'espace pro (biens, propriétaires, clients, visites, contrats, paiements, utilisateurs) en lecture seule.
- **ADMIN** : a les mêmes droits que l'agent sur toutes les visites, en désignant l'agent qui les accompagne. Il gère en plus les utilisateurs, et est le seul à pouvoir supprimer des biens, des propriétaires ou des clients et à corriger un paiement. Il n'établit pas de contrat.

## API REST

URL de base : `http://localhost:8081/api`

Le directeur a accès en lecture (`GET`) à toutes les routes ouvertes à AGENT ou ADMIN.

| Préfixe | Accès | Description |
|---|---|---|
| `/auth` | public | `client/login`, `pro/login`, `client/inscription`, `moi`, `logout` |
| `/catalogue` | public (GET) | liste filtrée des biens, villes, détail d'un bien, `actualites` (cinq publications en ligne au maximum) |
| `/photos/{nom}` | public (GET) | photos envoyées depuis un ordinateur |
| `/profil` | tout utilisateur connecté | consulter et modifier son profil, changer son mot de passe (`/profil/mot-de-passe`) |
| `/mon-espace/visites` | CLIENT | ses visites, demande, modification d'une demande, annulation |
| `/mon-espace/contrats` | CLIENT | ses contrats signés, détail, échéancier, paiements d'une vente |
| `/biens` | AGENT, ADMIN | CRUD, statut, photos par URL ou par fichier (`/{id}/photos/fichier`, multipart, 5 Mo maximum), répartition |
| `/proprietaires` | AGENT, ADMIN | CRUD, biens d'un propriétaire, activation, classement |
| `/clients` | AGENT, ADMIN (suppression : ADMIN) | liste et recherche `q`, fiche, création, modification ; `DELETE` supprime le client, ou le désactive s'il a une visite ou un contrat. Son historique : `/visites?clientId=` et `/contrats?clientId=` |
| `/tableau-de-bord` | AGENT, ADMIN | indicateurs et séries mensuelles (`mois` : 1 à 36) |
| `/visites` | AGENT, ADMIN | liste filtrable, `planning`, `agenda`, historique d'un bien (`/bien/{id}`), `statistiques`, planification, reprogrammation, `confirmation` et `refus` d'une demande, `cloture`, `annulation`, `commentaire`, suppression |
| `/contrats` | AGENT, ADMIN | recherche, création et modification des brouillons (AGENT seulement, au nom de l'agent connecté), suppression des brouillons, `activation`, `terminaison`, `resiliation`, échéancier (`/{id}/echeances`) |
| `/paiements` | AGENT, ADMIN | échéances filtrables, `impayes`, `prochaines`, `statistiques`, `journal` et `journal/export` (CSV), détail d'une échéance, `/{id}/encaissements` (paiement total ou partiel d'un loyer) |
| `/contrats/{id}/paiements-vente` | AGENT, ADMIN | paiement du prix d'une vente signée : situation et enregistrement |
| `/encaissements/{id}` | AGENT, ADMIN (correction : ADMIN) | `recu`, correction d'un paiement avec motif (`PUT`) |
| `/mon-espace/paiements` | CLIENT | ses paiements et leurs reçus (`/{id}/recu`) |
| `/actualites` | AGENT, ADMIN | CRUD des actualités et des événements, en brouillon ou publiés |
| `/utilisateurs` | ADMIN | gestion des comptes agents et administrateurs, réinitialisation d'un mot de passe à `12345678` |

### Swagger et Postman

Les deux demandent un backend démarré (étape 4), et utilisent les comptes de démonstration (étape 5).

**Swagger** : ouvrir `http://localhost:8081/swagger-ui.html`. Toutes les routes y sont listées par module, avec leurs champs.
Pour les essayer : ouvrir « 01. Connexion », puis `POST /api/auth/pro/login`, **Try it out**, saisir l'email et le mot de passe, **Execute**.
Les autres routes sont ensuite accessibles selon le rôle du compte.

**Postman** : le fichier `postman/SweetSpace.postman_collection.json` contient 136 requêtes prêtes, qui couvrent les 96 routes, y compris les refus (400, 401, 403, 404, 409).

1. Dans Postman : **Import**, puis choisir ce fichier.
2. Lancer toute la collection avec **Run**, ou ouvrir une requête et cliquer sur **Send**. Une requête réutilise ce que les précédentes ont créé : suivre l'ordre des dossiers.
3. L'adresse du backend, les emails et les mots de passe se changent dans l'onglet **Variables** de la collection.

La connexion (cookie) et le jeton CSRF sont gérés automatiquement.
La collection crée de **vraies données**, nommées « Postman » : les contrats signés et leurs paiements restent en base. La lancer de préférence sur une base de démonstration.

## Installation et lancement

Le projet se lance de façon classique, avec les mêmes étapes sous Linux, macOS et Windows : la base, le backend, puis le frontend. Seule la base tourne dans Docker ; le backend et le frontend tournent directement sur la machine.

| Étape | Quand |
|---|---|
| 1. Installer les prérequis | une seule fois |
| 2. Cloner le dépôt et créer le fichier `.env` | une seule fois |
| 3. Installer les dépendances du frontend et télécharger les images | une seule fois |
| 4. Lancer la base, le backend et le frontend | à chaque fois |
| 5. Charger les données de base | une seule fois, backend démarré |

### 1. Installer les prérequis

| Outil | Version | Vérification |
|---|---|---|
| Java (JDK) | 21 | `java -version` |
| Docker + Docker Compose | Compose v2 ou plus récent | `docker compose version` |
| Node.js (avec npm) | 20.19+ ou 22.12+ (exigé par Vite 8) | `node -v` |

Maven n'est pas à installer : le wrapper `mvnw` (`mvnw.cmd` sous Windows) est fourni.

| Système | Installation |
|---|---|
| **Linux** (Debian, Ubuntu) | `sudo apt install openjdk-21-jdk lsof` (selon la version, JDK 21 à prendre sur [adoptium.net](https://adoptium.net)) ; Docker Engine : [docs.docker.com/engine/install](https://docs.docker.com/engine/install/) ; Node.js : [nodejs.org](https://nodejs.org) |
| **macOS** (Homebrew) | `brew install --cask temurin@21 docker-desktop` puis `brew install node` ; ouvrir ensuite Docker Desktop |
| **Windows** 10 ou 11 | dans PowerShell : `winget install EclipseAdoptium.Temurin.21.JDK`, `winget install Docker.DockerDesktop`, `winget install OpenJS.NodeJS.LTS` ; ouvrir ensuite Docker Desktop, puis un **nouveau** terminal |

Sous macOS et Windows, **Docker Desktop doit être ouvert** avant chaque lancement.

Ports à laisser libres : **3307** (MySQL), **8081** (backend) et **5173** (frontend).

### 2. Cloner le dépôt et créer le fichier `.env`

```bash
git clone https://github.com/ibrahim-info/agenceimmo.git
cd agenceimmo
```

Copiez ensuite le modèle `.env.example` en `.env`, à la racine du projet :

| Système | Commande |
|---|---|
| Linux, macOS | `cp .env.example .env` |
| Windows (PowerShell) | `Copy-Item .env.example .env` |
| Windows (invite de commandes) | `copy .env.example .env` |

Ouvrez `.env` et **remplacez les mots de passe et `JWT_SECRET` par vos propres valeurs, avant le premier lancement de Docker**. Utilisez des lettres, des chiffres, `-` et `_` : les caractères `$`, `#`, `\`, les guillemets et les espaces ne sont pas lus de la même façon par Docker et par le backend.

Le fichier `.env` est ignoré par git et ne doit jamais être commité.

| Variable | Lue par | Rôle |
|---|---|---|
| `DB_ROOT_PASSWORD` | Docker | mot de passe `root` du MySQL Docker (obligatoire) |
| `DB_USERNAME` | Docker et backend | utilisateur de la base, `agence_user` par défaut |
| `DB_PASSWORD` | Docker et backend | mot de passe de cet utilisateur (obligatoire pour Docker) |
| `DB_URL` | backend | adresse de la base, `jdbc:mysql://localhost:3307/agence_immobiliere` par défaut |
| `JWT_SECRET` | backend | clé de signature des jetons de connexion, 32 caractères au minimum |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | backend | premier administrateur, créé au démarrage s'il n'en existe aucun |

Docker Compose et le backend lisent tous les deux ce fichier : il n'y a **aucune variable à charger dans le terminal**. Le backend doit seulement être lancé depuis la racine du projet.

Comportement du backend selon ces variables :
- **`JWT_SECRET`**
  - absent : une clé aléatoire est générée, et toutes les sessions sont perdues à chaque redémarrage ;
  - de moins de 32 caractères : le backend refuse de démarrer.
- **`ADMIN_EMAIL` / `ADMIN_PASSWORD`**
  - absents, alors qu'aucun administrateur n'existe : aucun compte admin n'est créé, et un avertissement s'affiche dans les logs ;
  - si un administrateur existe déjà, ces variables sont ignorées.
- **`DB_USERNAME` / `DB_PASSWORD`**
  - absents : le backend utilise par défaut `agence_user` et `agence_password`, les valeurs de `.env.example`.
- **`DB_URL`**
  - absent : le backend utilise le MySQL de Docker, sur le port 3307.

#### Ce que fait Docker au premier lancement

Aucun MySQL n'est à installer, et rien n'est à créer à la main. Au premier `docker compose up -d`, le volume `mysql_data` est vide, et Docker crée automatiquement :

- la base `agence_immobiliere` et ses tables (`database/01-schema.sql`) ;
- l'utilisateur `DB_USERNAME`, avec le mot de passe `DB_PASSWORD` et tous les droits sur cette base.

Aux lancements suivants, cette initialisation n'est pas rejouée : les données sont **conservées** dans le volume, même après `docker compose stop`, `docker compose down` ou un redémarrage de la machine.

> Les identifiants sont donc fixés à la **première** création du volume : modifier ensuite `DB_USERNAME`, `DB_PASSWORD` ou `DB_ROOT_PASSWORD` dans `.env` ne les change pas dans MySQL.
> Pour repartir de zéro avec d'autres identifiants, il faut supprimer le volume avec `docker compose down -v`, ce qui **supprime définitivement toutes les données**.

> Le nom du volume vient du nom du dossier (`agenceimmo_mysql_data` pour `agenceimmo` ou `AgenceImmo`). Deux copies du projet dans des dossiers de même nom partagent donc la même base : elles doivent avoir les mêmes identifiants dans leur `.env`.

#### Utiliser un MySQL installé sur la machine (facultatif)

Dans `.env`, indiquez l'adresse de ce MySQL et un utilisateur qui y existe déjà :

```env
DB_URL=jdbc:mysql://localhost:3306/agence_immobiliere
DB_USERNAME=votre_utilisateur
DB_PASSWORD=votre_mot_de_passe
```

La base `agence_immobiliere` doit exister ; le backend y crée les tables manquantes. Dans ce cas, ne lancez ni `docker compose up -d`, ni `demarrer.sh`, ni `preparer.mjs donnees` : ils utilisent toujours le MySQL de Docker.

### 3. Installer les dépendances du frontend et télécharger les images

Identique sur tous les systèmes, à la racine du projet :

```bash
cd frontend
npm install
cd ..
node scripts/preparer.mjs images
```

Les images ne sont pas dans git : le script les télécharge depuis leurs sources (Pexels et Wikimedia Commons, listées dans les fichiers `SOURCES.md`). Faites-le **avant** de lancer le frontend. Si une image du site manque quand même, relancez cette commande, puis `npm run dev`.

### 4. Lancer le projet

**Terminal 1, base de données** (à la racine du projet, même commande partout) :

```bash
docker compose up -d
docker compose ps        # attendre l'état « healthy »
```

**Terminal 1, backend**, une fois la base prête :

| Système | Commande |
|---|---|
| Linux, macOS | `./mvnw spring-boot:run` |
| Windows (PowerShell) | `.\mvnw.cmd spring-boot:run` |
| Windows (invite de commandes) | `mvnw.cmd spring-boot:run` |

Attendez la ligne `Started AgenceImmoApplication`. Pour vérifier, ouvrez `http://localhost:8081/api/catalogue` : la page renvoie du JSON.

**Terminal 2, frontend** (même commande partout) :

```bash
cd frontend
npm run dev
```

**Depuis un IDE** (IntelliJ IDEA, Eclipse, VS Code) : lancez la classe `AgenceImmoApplication` avec la racine du projet comme dossier de travail (*Working directory*), sinon le fichier `.env` n'est pas trouvé. L'extension ou le plugin Lombok doit être actif. La base et le frontend se lancent comme ci-dessus.

### 5. Charger les données de base

**Une fois le backend démarré**, dans un autre terminal, à la racine du projet (même commande partout) :

```bash
node scripts/preparer.mjs donnees
```

Rechargez ensuite la page du site. Toutes les commandes du script :

| Commande | Effet |
|---|---|
| `node scripts/preparer.mjs images` | télécharge les images manquantes |
| `node scripts/preparer.mjs donnees` | charge les données, seulement si la base ne contient aucun bien |
| `node scripts/preparer.mjs donnees --forcer` | recharge les données : les biens `DEMO-` reprennent leurs valeurs d'origine |

Une base qui contient déjà des biens n'est pas modifiée, sauf avec `--forcer`. Si un téléchargement échoue, relancez la commande : seules les images manquantes sont reprises.

Sont ajoutés 14 biens fictifs avec leurs photos (références `DEMO-2026-0001` à `0014`), 5 propriétaires, 5 clients, 8 visites, 5 contrats, les échéances des locations et 17 paiements avec leurs reçus, et 5 publications pour l'accueil (3 événements, 2 actualités). Le chargement peut être relancé sans créer de doublons.

Comptes de démonstration, tous avec le mot de passe `demo2026` :

| Espace | Rôle | Email |
|---|---|---|
| Pro | Agent | `agent@sweetspace.test` |
| Pro | Directeur (lecture seule) | `directeur@sweetspace.test` |
| Pro | Administrateur | `admin@sweetspace.test` |
| Client | Clients | `amira@client.test`, `youssef@client.test`, `mariem@client.test`, `karim@client.test`, `salma@client.test` |

### Utiliser l'application

| Adresse | Pour qui | Connexion |
|---|---|---|
| `http://localhost:5173/` | Clients | inscription libre depuis `/inscription`, ou compte créé par un agent |
| `http://localhost:5173/espace-pro` | Agents, administrateurs, directeur | avec `ADMIN_EMAIL` / `ADMIN_PASSWORD` la première fois |
| `http://localhost:8081/swagger-ui.html` | Développeurs | documentation de l'API, voir [Swagger et Postman](#swagger-et-postman) |

L'administrateur crée ensuite les comptes des agents depuis la page **Utilisateurs**.

**Accès à l'espace pro** : le site public n'affiche aucun lien vers la connexion du personnel. Il faut saisir l'adresse `/espace-pro` dans le navigateur, **sans être connecté avec un compte client**. Si un compte client est connecté, il reste dans son espace : déconnectez-le d'abord.

### Raccourci facultatif sous Linux : `demarrer.sh`

Ce script enchaîne les étapes 4 et 5 en une commande. Il n'est pas nécessaire. Les étapes 1 à 3 restent à faire avant. Il fonctionne aussi sous macOS et WSL 2. À la racine du projet :

```bash
chmod +x demarrer.sh mvnw     # la première fois seulement, si besoin
./demarrer.sh
```

- Le script libère d'abord les ports 8081 et 5173 en arrêtant le programme qui les occupe (une ancienne instance, en général).
- Il télécharge les images manquantes, puis démarre la base de données, le backend et le frontend.
- Si la base ne contient aucun bien, il y charge les [données de base](#5-charger-les-données-de-base).
- `Ctrl+C` arrête le frontend et le backend ; la base de données continue de tourner.

**macOS** : `lsof`, utilisé par le script, est déjà installé. Si plusieurs JDK sont présents, choisissez le 21 avant de lancer le script : `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.

**Windows avec WSL 2** : dans Docker Desktop, activez *Settings → Resources → WSL Integration*. Dans le terminal Ubuntu, installez Java 21, Node.js et `lsof` comme sous Linux, puis clonez le projet dans le dossier personnel de WSL (et non sous `/mnt/c`, plus lent).

`demarrer.sh` ne fonctionne ni dans PowerShell, ni dans l'invite de commandes : suivez alors les étapes ci-dessus.

### Arrêter le projet

- Backend et frontend : `Ctrl+C` dans leur terminal.
- Base de données : `docker compose stop`, ou `docker compose down` pour supprimer le conteneur. Les données sont conservées dans les deux cas.

### Réglages

- **Base** : MySQL de Docker sur `localhost:3307`, base `agence_immobiliere`, données dans le volume Docker `mysql_data`. Adresse modifiable avec `DB_URL` dans `.env`.
- **Adresse de l'API** : le frontend appelle `http://localhost:8081/api`. Pour en changer, créez `frontend/.env.local` contenant `VITE_API_URL=...`.
- **CORS** : si le frontend n'est pas servi sur `http://localhost:5173`, autorisez son origine avec la propriété `app.cors.origines`.
- **Identité de l'agence** (nom, adresse, téléphones, email) : `frontend/src/utils/agence.js`. Les numéros et l'email sont affichés en texte simple, non cliquable.
- **Actualités et événements de la page d'accueil** : menu **Actualités** de l'espace pro. Sans publication en ligne, la section n'apparaît pas ; un événement disparaît après son dernier jour. Le bouton « Réserver mon rendez-vous » n'a pas encore d'action.
- **Carte d'un bien** : champ facultatif « Emplacement sur la carte » du formulaire du bien. Il accepte un quartier, un lien Google Maps (long, court `maps.app.goo.gl` ou code d'intégration) ou des coordonnées. Vide, la carte montre la ville. Son contenu est public. Ouvrir un lien court demande une connexion Internet au backend.
- **Photos envoyées** : enregistrées dans `uploads/photos/` (propriété `app.photos.dossier`), dossier ignoré par git.
- **Build de production du frontend** : `npm run build`, résultat dans `frontend/dist/`.

## Tests

Les tests sont des tests d'API (`@SpringBootTest` + MockMvc) :

| Classe | Tests |
|---|---|
| `AuthApiTest` | 12 |
| `ClientApiTest` | 7 |
| `BienApiTest` | 11 |
| `EmplacementCarteServiceTest` (test unitaire, sans base) | 3 |
| `ProprietaireApiTest` | 5 |
| `ContratApiTest` | 11 |
| `VisiteApiTest` | 10 |
| `PaiementApiTest` | 5 |
| `TableauBordApiTest` | 2 |
| `ActualiteApiTest` | 4 |
| `AgenceImmoApplicationTests` (chargement du contexte) | 1 |
| **Total** | **71** |

Ils utilisent la **vraie base MySQL**. Chaque test est annulé à la fin (rollback), donc aucune donnée ne reste en base.
La base doit être démarrée et le fichier `.env` présent :

```bash
docker compose up -d
./mvnw test          # Windows : .\mvnw.cmd test
```

Résultat attendu : `Tests run: 71, Failures: 0, Errors: 0` et `BUILD SUCCESS`.

## Problèmes fréquents

| Symptôme | Cause probable |
|---|---|
| `Communications link failure` au démarrage du backend | MySQL n'est pas démarré, ou n'est pas encore `healthy` |
| `Access denied for user` | le backend n'est pas lancé depuis la racine du projet (`.env` introuvable), ou les identifiants diffèrent de ceux utilisés à la création du volume (voir [Ce que fait Docker au premier lancement](#ce-que-fait-docker-au-premier-lancement)) |
| `required variable DB_PASSWORD is missing a value` (ou `DB_ROOT_PASSWORD`) | le fichier `.env` n'existe pas ou est incomplet : copier `.env.example` en `.env` |
| `JWT_SECRET doit contenir au moins 32 caractères` | `JWT_SECRET` est trop court |
| Impossible de se connecter à l'espace pro | aucun administrateur n'a été créé : renseigner `ADMIN_EMAIL` / `ADMIN_PASSWORD`, puis redémarrer le backend |
| Erreur CORS dans le navigateur | le frontend n'est pas servi sur `http://localhost:5173` |
| `Port 8081 / 3307 already in use` | une autre application utilise déjà ce port. Linux, macOS : `lsof -i :8081` ; PowerShell : `Get-NetTCPConnection -LocalPort 8081` |
| `Cannot connect to the Docker daemon` | Docker Desktop n'est pas ouvert (macOS, Windows), ou le service Docker est arrêté (Linux : `sudo systemctl start docker`) |
| PowerShell refuse d'exécuter `npm` (« l'exécution de scripts est désactivée ») | utiliser `npm.cmd install` et `npm.cmd run dev`, ou l'invite de commandes |
| `Permission denied` sur `./mvnw` ou `./demarrer.sh` | `chmod +x mvnw demarrer.sh` |
| Erreur de version de Java à la compilation | `java -version` doit afficher 21 ; sinon, faire pointer `JAVA_HOME` sur le JDK 21 |
