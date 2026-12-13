
# État d'avancement du projet AgenceImmo

*Dernière mise à jour : 13/12/2026 (branche `feature/test`)*

## Résumé

Le socle de l'application fonctionne de bout en bout : la base MySQL, le backend Spring Boot et le frontend React communiquent.
Les modules **authentification**, **utilisateurs**, **biens**, **catalogue**, **propriétaires**, **contrats**, **visites** et **paiements** sont terminés, côté backend comme côté frontend.
Les **paiements** couvrent les loyers (échéances, retards, impayés) et le prix des ventes. Les paiements partiels sont possibles, chaque paiement a son reçu, et le suivi se fait sur une page dédiée avec export CSV.
La **liste des clients** en back-office existe, en lecture seule.
Le module **visites** reprend le premier travail de la branche `feature/gestion-visites` (commit `030bb35`) et ajoute les demandes de visite des clients.
Rien n'est encore commité depuis le commit `7842811`.

| Fonctionnalité (CLAUDE.md) | Backend | Frontend | État |
|---|---|---|---|
| Gestion des utilisateurs | ✅ | ✅ | Terminé |
| Gestion des agents | ✅ (via utilisateurs) | ✅ | Terminé |
| Gestion des clients | 🟡 inscription, profil, liste avec recherche | 🟡 liste en lecture seule | Partiel |
| Gestion des biens immobiliers | ✅ | ✅ | Terminé |
| Gestion des propriétaires | ✅ | ✅ | Terminé |
| Recherche de biens | ✅ | ✅ | Terminé |
| Dashboard administrateur et agent | 🟡 répartition des biens | 🟡 | Partiel |
| Gestion des visites | ✅ | ✅ | Terminé (13/12/2026) |
| Gestion des contrats | ✅ | ✅ | Terminé (13/12/2026) |
| Gestion des paiements | ✅ | ✅ | Terminé (13/12/2026) |

## Vérifications effectuées le 13/12/2026

- **Compilation du backend** : OK.
- **Tests** : 52 tests, 0 échec, 0 erreur (`ContratApiTest` 11, `AuthApiTest` 11, `VisiteApiTest` 10, `BienApiTest` 10, `PaiementApiTest` 5, `ProprietaireApiTest` 4, `AgenceImmoApplicationTests` 1).
- **Script SQL** `database/01-schema.sql` : exécuté sans erreur sur une base vide temporaire.
- **Migrations** :
  - `database/migrations/2026-12-13-visites-demandes.sql` : appliquée à la base locale (table `visite` vide) ;
  - `database/migrations/2026-12-13-paiements-ventes.sql` : testée sur une base temporaire contenant un ancien paiement de loyer. Sur la base locale (table `encaissement` vide), le même changement a été fait à la main et par Hibernate.
- Les pages du frontend n'ont pas été testées dans un navigateur : seul le build a été vérifié.
- **Build du frontend** (`npm run build`) : OK.

## Infrastructure

| Élément | État |
|---|---|
| Maven (wrapper `mvnw`), Java 21, Spring Boot 4.2.0 | ✅ |
| MySQL 8.4 dans Docker (`docker-compose.yml`), port 3307, avec healthcheck | ✅ |
| Variables sensibles dans `.env` (non versionné), chargé aussi par Spring (`spring.config.import`) | ✅ |
| Hibernate en `ddl-auto=update` | ✅ |
| Script `database/01-schema.sql`, exécuté par Docker au premier démarrage (contrats et paiements inclus) | 🟡 non commité |
| Script `demarrer.sh` (base, backend et frontend en une commande) | 🟡 non commité |
| Création automatique du premier administrateur (`InitialisationAdmin`) | ✅ |
| CORS configuré pour `http://localhost:5173` | ✅ |
| README complet (installation, API, tests, dépannage) | ✅ |

## Backend

Package racine : `tn.com.agenceimmo`, découpé par fonctionnalité. Chaque module suit `entity / repository / service / controller / dto`.

### Socle commun (`commun`, `configuration`)
- `EntiteAuditable` : dates de création et de modification automatiques (JPA Auditing).
- `PageResponseDTO` : format de pagination commun.
- `NumerotationService` + table `compteur_numero` : numéros annuels uniques `PREFIXE-AAAA-NNNNN` (contrats `CTR`, reçus `REC`), avec incrémentation atomique.
- Gestion centralisée des erreurs (`GestionnaireErreurs`) avec des exceptions métier : `RessourceIntrouvableException`, `RegleMetierException`, `DonneesInvalidesException`, `ConnexionRefuseeException`.

### Sécurité (`security`, `auth`)
- Authentification par **JWT stocké dans un cookie** (durée : 8 h), sans session côté serveur.
- Mots de passe hachés avec BCrypt.
- `versionSession` sur l'utilisateur : la déconnexion ou la désactivation d'un compte invalide les anciens jetons.
- Protection CSRF adaptée aux SPA.
- Règles d'accès :
  - public : `/api/auth/**` et `GET /api/catalogue/**` ;
  - CLIENT : `/api/mon-espace/**` ;
  - ADMIN : `/api/utilisateurs/**`, ainsi que la suppression des biens et des propriétaires ;
  - DIRECTEUR : toutes les requêtes `GET` de l'espace pro, y compris `/api/utilisateurs` ; aucune écriture (403) ;
  - AGENT ou ADMIN : tout le reste.
- Endpoints `/api/auth` : `client/login`, `pro/login`, `client/inscription`, `moi`, `logout`.

### Utilisateurs (`utilisateur`)
- Entités : `Utilisateur` (héritage JOINED), `Administrateur`, `Agent`, `Directeur`, `Client` ; rôles `ADMIN`, `AGENT`, `DIRECTEUR`, `CLIENT`.
- **Directeur** (13/12/2026) : rôle `DIRECTEUR` du cahier (« Direction »), en lecture seule sur tout l'espace pro, comptes compris. Dans l'interface, les boutons d'écriture lui sont masqués et les pages de création ou de modification refusées ; un bandeau « Direction, lecture seule » s'affiche dans le menu. Il se connecte par l'espace pro.
- **Agent** : `matricule` (existant) et `dateEmbauche` (13/12/2026), obligatoire à la création et à la modification d'un agent, pas dans le futur ; vide seulement pour un agent créé avant son ajout.
- `/api/utilisateurs` (ADMIN) : liste filtrée par rôle, consultation, création d'un compte agent ou admin (avec son mot de passe initial), modification, activation et désactivation.
- Mot de passe : l'administrateur ne le saisit qu'à la création. Ensuite, il ne peut que le **réinitialiser à `12345678`** (`PATCH /api/utilisateurs/{id}/reinitialisation-mot-de-passe`), ce qui ferme les sessions du compte. Un mot de passe envoyé avec la modification d'un compte est ignoré. Il ne peut pas réinitialiser le sien (décision du 13/12/2026).
- Règles :
  - l'email est unique ;
  - seul un compte agent peut changer de rôle (entre AGENT et ADMIN) ;
  - un administrateur ne peut ni se désactiver lui-même, ni changer son propre rôle.
- `/api/profil` (**tout utilisateur connecté**, client, agent ou administrateur) : consulter et modifier son identité (nom, prénom, email, téléphone, et CIN pour un client) ; `PUT /api/profil/mot-de-passe` change son mot de passe, après vérification de l'actuel. Les autres sessions sont fermées, la session courante reçoit un nouveau cookie. Auparavant `/api/mon-espace/profil`, réservé aux clients.
- `/api/clients` (AGENT, ADMIN) : liste paginée des clients, avec recherche facultative `q` (nom, prénom, email, ou CIN exact), utilisée pour choisir le client d'un contrat.
- **CIN du client** : exactement 8 chiffres (carte d'identité tunisienne, pas de passeport), unique, obligatoire à l'inscription et à chaque modification du profil client (`fieldErrors.cin` sinon). La colonne reste facultative en base pour les comptes inscrits avant son ajout : ils le renseignent à leur prochaine modification de profil. Affiché dans la liste des clients du back-office. Migration : `database/migrations/2026-12-13-client-cin.sql`.

### Biens immobiliers (`bien`)
- Entité `Bien` :
  - types : appartement, maison, villa, terrain, bureau, local commercial ;
  - offre : vente ou location ;
  - jusqu'à 10 photos, ajoutées par URL ou **envoyées depuis l'ordinateur** ;
  - nombre de salles de bain, équipements (parking, jardin, piscine, climatisation…) et deux cases de mise en avant sur l'accueil, « Meilleures opportunités » et « Biens de prestige » (ajouts du 13/12/2026, absents du cahier des charges) ;
  - catalogue filtrable aussi par mise en avant, par référence et par « bureaux et commerces » (`professionnel=true`) ;
  - verrouillage optimiste (`version`).
- `/api/biens` : recherche multicritères paginée (`BienSpecifications`), consultation, création, modification, changement de statut, ajout et retrait de photos, suppression, répartition par statut et par ville.
- `/api/catalogue` (public) : biens visibles par les clients, liste des villes, détail d'un bien.
- Photos envoyées depuis l'ordinateur (`StockagePhotoService`, `PhotoController`) :
  - `POST /api/biens/{id}/photos/fichier` (multipart, champ `fichier`, 5 Mo maximum) ;
  - le fichier est enregistré dans `uploads/photos/` (propriété `app.photos.dossier`, dossier ignoré par git) sous un nom généré ; le bien garde l'adresse `/api/photos/{nom}`, servie publiquement comme le catalogue ;
  - le type est reconnu d'après le contenu du fichier (JPEG, PNG, GIF, WebP), pas d'après son nom ; seuls les noms générés peuvent être lus, ce qui empêche d'accéder à un autre fichier du serveur ;
  - le fichier est supprimé quand la photo est retirée ou le bien supprimé (après validation de la transaction), et aussi si l'ajout échoue.
- Règles métier implémentées :
  - RG-B1 : référence automatique `BIEN-AAAA-NNNN`, grâce à un compteur par année ;
  - RG-B2 : un bien ne peut être rattaché qu'à un propriétaire actif ;
  - RG-B3 : le prix de vente ou le loyer est obligatoire selon l'offre, et strictement positif ;
  - RG-B4 : `estVisitable()` (utilisée par les visites) et `estContractualisable()` (utilisée par les contrats) ;
  - RG-B5 : transitions de statut manuelles contrôlées (DISPONIBLE ↔ RESERVE / RETIRE ; VENDU et LOUE définitifs) ;
  - RG-B6 : un bien avec historique est retiré du marché au lieu d'être supprimé.
- RG-B6 tient compte des contrats et des visites : un bien qui a au moins un contrat (même en brouillon) ou une visite (même une simple demande) est retiré au lieu d'être supprimé. Supprimer un bien déjà retiré ne provoque plus d'erreur.

### Propriétaires (`proprietaire`)
- Personne physique (CIN) ou morale (raison sociale, matricule fiscal).
- `/api/proprietaires` : recherche texte et filtre actif/inactif, consultation, biens d'un propriétaire, création, modification, activation et désactivation, suppression, **classement par nombre de biens**.
- Règles :
  - RG-P1 : email, CIN et matricule fiscal sont uniques ;
  - RG-P3 : un propriétaire qui possède des biens est désactivé au lieu d'être supprimé ;
  - RG-P4 : un propriétaire inactif ne peut pas recevoir de nouveau bien.

### Contrats (`contrat`)
- Entités :
  - `Contrat`, abstraite, en héritage **JOINED** (même choix que pour les utilisateurs) : chaque table de type ne porte que ses colonnes, qui peuvent ainsi être `NOT NULL` ;
  - `ContratVente` : prix convenu, mode de paiement (comptant, crédit bancaire, échelonné), date de transfert ;
  - `ContratLocation` : loyer, caution, dates de début et de fin, durée en mois (calculée : un mois commencé compte), jour d'échéance (1 à 28), date et motif de résiliation.
- Relations : bien, client (`Client`) et agent (`Agent`) obligatoires ; le propriétaire est celui du bien.
- L'agent du contrat est **toujours l'agent connecté** : il n'est pas transmis par le formulaire, et un `agentId` envoyé est ignoré. Seul cet agent peut modifier son brouillon, et l'agent d'un contrat ne change jamais. L'administrateur consulte les contrats, les signe, les termine, les résilie et supprime les brouillons, mais n'en établit pas (décision du 13/12/2026).
- Numéro `CTR-AAAA-NNNNN` généré ; verrouillage optimiste (`version`).
- Cycle de vie : `BROUILLON` → `ACTIF` (signature) → `TERMINE` ou `RESILIE`.
- `/api/contrats` (AGENT, ADMIN) :
  - `GET` : recherche paginée par numéro, type, statut, bien, client, agent, période de signature (`du`, `au`), `finProche` (baux actifs finissant sous 30 jours) ;
  - `POST`, `PUT /{id}` : création et modification d'un brouillon, **par un agent uniquement** (403 pour un administrateur, règle dans `SecurityConfig`) ;
  - `PATCH /{id}/activation` (date de signature), `/{id}/terminaison` (date de transfert pour une vente), `/{id}/resiliation` (date et motif) ;
  - `DELETE /{id}` : suppression d'un brouillon.
- `/api/mon-espace/contrats` (CLIENT) : ses contrats signés (les brouillons sont cachés), leur détail et leur échéancier ; la commission, les observations et les coordonnées du propriétaire ne sont pas renvoyées.
- Règles :
  - RG-K1 : un seul contrat ACTIF par bien ; un client peut avoir plusieurs contrats actifs sur des biens différents ;
  - RG-K2 : le type du contrat doit correspondre au type d'offre du bien ;
  - le bien doit être DISPONIBLE ou RESERVE (RG-B4), le client un client actif, l'agent un compte agent actif. Ces points sont revérifiés à la signature ;
  - RG-K3 : la signature passe le bien à VENDU ou LOUE ;
  - RG-K4 : la fin ou la résiliation d'une location remet le bien à DISPONIBLE. Une location ne peut être *terminée* qu'une fois sa date de fin atteinte ; avant, il faut la résilier ;
  - RG-K5 : la signature d'une location génère une échéance par mois ;
  - RG-K6 : commission calculée automatiquement : 3 % du prix de vente, ou 1 mois de loyer. Les taux se règlent dans `application.properties` (`app.commission.taux-vente`, `app.commission.mois-loyer`) ;
  - RG-K7 : seul un brouillon peut être modifié ou supprimé ;
  - RG-K8 : chaque opération (contrat, statut du bien, échéances) est une seule transaction ;
  - RG-K9 : la résiliation exige une date (pas dans le futur, pas avant la signature) et un motif ; les échéances postérieures sans aucun règlement sont supprimées ;
  - une vente ne peut pas être résiliée (VENDU est définitif) ; elle est terminée avec la date de transfert de propriété, postérieure à la signature.

### Paiements (`paiement`)
- `PaiementLoyer` : une échéance par contrat de location, par mois et par année (contrainte d'unicité, RG-L2), avec montant dû, montant payé, date d'échéance et statut (`EN_ATTENTE`, `PARTIEL`, `PAYE`, `EN_RETARD`).
- `Encaissement` : un paiement reçu, total ou partiel, avec son numéro de reçu unique `REC-AAAA-NNNNN`, son montant, sa date, son mode (espèces, virement, chèque) et une observation interne.
  - Il est toujours rattaché à un contrat. Pour un loyer, il est aussi rattaché à l'échéance réglée ; pour une vente, au contrat de vente seul.
  - Ainsi, le journal, les reçus, les corrections et l'export se font sur une seule table, sans dupliquer la logique.
  - **Écart avec le cahier des charges** : celui-ci place le reçu sur `PaiementLoyer`, ce qui ne permet qu'un reçu par échéance. Avec des paiements partiels cumulés (RG-L4) et un reçu par paiement (RG-L6), chaque paiement a besoin de sa propre ligne.
  - **Ajout au cahier des charges** : celui-ci ne prévoit pas de paiement de vente. Décision du 13/12/2026 : rattacher un paiement de vente au contrat de vente.
- **Statut d'une échéance** : il est calculé par une seule règle, `PaiementLoyer.actualiserStatut`. Une échéance soldée est `PAYE`. Une échéance non soldée dont la date est dépassée est `EN_RETARD`, même si elle est en partie réglée (RG-L3). Sinon, l'échéance est `PARTIEL` si une partie est réglée, `EN_ATTENTE` sinon. La règle s'applique :
  - à la création des échéances (un bail commencé avant sa signature a tout de suite des échéances en retard) ;
  - après chaque paiement et chaque correction ;
  - chaque nuit à 00:05 (`TacheRetardsLoyers`, `@Scheduled`, heure réglable avec `app.paiements.cron-retards`) ;
  - au démarrage du backend, pour rattraper les nuits où il était arrêté.
- **Loyers** :
  - `GET /api/contrats/{id}/echeances` : échéancier avec total dû, total payé et reste à payer ;
  - `POST /api/paiements/{id}/encaissements` : paiement total ou partiel d'une échéance. Un montant supérieur au reste à payer est refusé en 409 (RG-L4, RG-L5). Cette route remplace `POST /api/echeances/{id}/paiements`.
- **Ventes** :
  - `GET` et `POST /api/contrats/{id}/paiements-vente` : situation (prix convenu, total payé, reste, statut) et paiements reçus, puis enregistrement d'un paiement ;
  - le contrat doit être signé ;
  - les paiements se cumulent sans jamais dépasser le prix convenu (409) ;
  - le contrat est verrouillé pendant l'enregistrement, pour que deux paiements simultanés ne dépassent pas le prix.
- **Suivi** (section 10.5) :
  - `GET /api/paiements` : échéances filtrables par contrat, client, bien, statut, mois, année et période ;
  - `/impayes` : échéances en retard ou partielles, les plus anciennes d'abord ;
  - `/prochaines` : échéances non soldées dues dans les 7 jours ;
  - `/{id}` : détail d'une échéance avec son contrat ;
  - `/statistiques?du&au` : loyers dus et réglés sur la période, taux de recouvrement, loyers et ventes encaissés, encaissements par mois, loyers par propriétaire, impayés à ce jour ;
  - `/journal` : tous les paiements reçus, filtrables par type, contrat, client, bien, numéro de reçu et période. C'est l'historique d'un locataire quand on filtre par client ;
  - `/journal/export` : le même journal en CSV, au format d'un tableur français (`;`, virgule décimale, BOM UTF-8, valeurs commençant par `=`, `+`, `-` ou `@` neutralisées).
- **Reçus et corrections** :
  - `GET /api/encaissements/{id}/recu` : le reçu, avec la situation actuelle de ce qu'il règle ;
  - `PUT /api/encaissements/{id}` : correction par l'administrateur seul (RG-L7) du montant, de la date et du mode, avec un motif obligatoire. Le numéro de reçu ne change pas, l'échéance est recalculée, et le total ne peut toujours pas dépasser le montant dû.
- **Espace client** (lecture seule) :
  - `/api/mon-espace/paiements` : historique des paiements du client ;
  - `/api/mon-espace/paiements/{id}/recu` : reçu, sans les observations internes ;
  - `/api/mon-espace/contrats/{id}/echeances` et `/paiements-vente` : situation d'un contrat.
- **Droits** :
  - agents et administrateurs enregistrent les paiements et consultent tout ;
  - seul l'administrateur corrige un paiement ;
  - le client ne voit que ses propres paiements. Le paiement d'un autre client répond « introuvable ».
- **Non fait volontairement** : le paiement en ligne, que le cahier des charges exclut. Le client consulte ; c'est l'agence qui enregistre les paiements.

### Visites (`visite`)
- `Visite` : bien, client, agent, date et heure, durée (15 à 180 minutes, 45 par défaut), statut, compte rendu de l'agent, intérêt du client, motif d'annulation. Ajouts au cahier des charges pour les demandes des clients : `demandeeParClient`, `messageClient`, `annuleeParClient`, `motifRefus` ; l'agent est vide tant qu'une demande n'est pas confirmée.
- Statuts : `DEMANDEE` → `PLANIFIEE` (confirmation) ou `REFUSEE` ; `PLANIFIEE` → `EFFECTUEE` ou `ANNULEE`. `EFFECTUEE`, `ANNULEE` et `REFUSEE` sont définitifs. **Ajout au cahier des charges** : celui-ci ne prévoit que `PLANIFIEE`, `EFFECTUEE` et `ANNULEE`, car les clients n'y ont pas de compte.
- Back-office, `/api/visites` :
  - liste filtrable (agent, bien, client, statut, période), détail, planning d'un agent, historique d'un bien (`/bien/{id}`), agenda du jour et de la semaine, statistiques par bien et par mois ;
  - planification directe (`POST`), reprogrammation (`PUT`), confirmation d'une demande (`PATCH /{id}/confirmation`), refus (`/refus`), clôture (`/cloture`), annulation (`/annulation`), compte rendu (`/commentaire`), suppression.
- Espace client, `/api/mon-espace/visites` : liste et détail de ses visites, demande (`POST`), modification d'une demande (`PUT`), annulation (`PATCH /{id}/annulation`). Le client ne voit jamais le compte rendu de l'agent ni son avis sur l'intérêt.
- Règles :
  - RG-V1 : seul un bien DISPONIBLE peut être demandé, planifié ou confirmé ;
  - RG-V2, RG-V3 : pas de chevauchement de créneaux pour un même bien ou un même agent. Seules les visites planifiées ou effectuées occupent un créneau ; une demande non confirmée ne bloque personne, mais un client ne peut pas demander un créneau déjà pris sur le bien ;
  - RG-V4 : la date d'une demande, d'une planification ou d'une confirmation est dans le futur ;
  - RG-V5 : transitions ci-dessus, motif obligatoire pour annuler ou refuser ;
  - RG-V6 : une visite n'est marquée effectuée qu'une fois son créneau commencé ;
  - RG-V7 : le compte rendu reste modifiable quel que soit le statut ;
  - un client n'a qu'une visite en cours (demandée ou planifiée) par bien ;
  - le client modifie sa demande tant qu'elle est `DEMANDEE`, et l'annule tant qu'elle n'a pas commencé ;
  - une visite issue d'une demande de client ne se supprime pas : elle se refuse ou s'annule.
- Droits (section 3.6) :
  - un agent voit et gère ses visites, ainsi que les demandes en attente. Il agit toujours en son nom : il devient l'agent de la visite qu'il planifie ou confirme ;
  - l'administrateur voit et gère toutes les visites, et désigne l'agent qui accompagnera la visite ;
  - un agent désactivé (ou passé administrateur) ne reçoit plus de visite ;
  - un client ne voit que ses visites : celle d'un autre client répond « introuvable ».
- Le bien et l'agent sont verrouillés pendant la vérification des créneaux : deux planifications simultanées sur l'un d'eux sont traitées l'une après l'autre.

### Base de données
Tables présentes dans `database/01-schema.sql` :
- `utilisateur`, `administrateur`, `agent`, `client` ;
- `proprietaire` ;
- `bien`, `bien_photo`, `compteur_reference` ;
- `contrat`, `contrat_vente`, `contrat_location` ;
- `paiement_loyer`, `encaissement`, `compteur_numero` ;
- `visite` (l'agent peut être vide pour une demande ; une contrainte `CHECK` l'impose pour une visite planifiée ou effectuée).

Une base créée avant le 13/12/2026 doit recevoir la migration `database/migrations/2026-12-13-visites-demandes.sql`. En effet, Hibernate ajoute les colonnes manquantes, mais il ne modifie ni la liste d'un ENUM ni le caractère obligatoire d'une colonne. Ce dossier n'est pas exécuté par le conteneur MySQL.

Les clés étrangères sont en `ON DELETE RESTRICT`. Des contraintes `CHECK` imposent :
- des montants et une superficie strictement positifs ;
- une durée de visite entre 15 et 180 minutes ;
- un jour d'échéance entre 1 et 28, une date de fin de bail postérieure au début ;
- un montant payé jamais supérieur au montant dû.

Ces contraintes `CHECK` ne sont créées que par le script SQL, pas par Hibernate : sur une base créée par `ddl-auto=update`, seul le code Java les applique.

## Frontend

React 19, Vite 8 et React Router, en JavaScript (`.jsx`). Le CLAUDE.md mentionne TypeScript, mais il n'est pas utilisé.

### Socle
- `AuthContext` : utilisateur connecté.
- `ProtectedRoute` et `RoleRoute` : routes protégées par connexion et par rôle.
- Services d'appel à l'API : `api.js` (avec `telecharger` pour l'export CSV), `authService`, `bienService`, `catalogueService`, `contratService`, `paiementService`, `proprietaireService`, `utilisateurService`, `visiteService`.
- Composants partagés : alerte, badges, pagination, champ de formulaire, tableau des biens, sélecteur de propriétaire, bouton de confirmation, etc.
- Composants des contrats : `TableauContrats`, `ConditionsContrat` (parties et conditions), `Echeancier` (échéances, reçus, formulaire d'encaissement), `SelecteurClient`, `BadgeContrat`, `BadgeEcheance`.
- Composants des paiements :
  - `FormulairePaiement` : saisie, commune aux loyers et aux ventes ;
  - `SituationVente` : prix, payé, reste et paiements d'une vente ;
  - `TableauPaiements` (journal) et `TableauEcheances` (impayés et prochaines échéances) ;
  - `Recu` : reçu imprimable, avec la correction pour l'administrateur.

  `BadgeEcheance` précise « (partiel) » sur une échéance en retard déjà en partie réglée.
- Composants des visites : `TableauVisites`, `BadgeVisite`, `ChampAgent` (choix de l'agent pour l'administrateur, « vous » pour un agent).
- Utilitaires : formatage, formulaires, hooks `useChargement` et `useFiltres`.

### Front-office (clients)
| Page | État |
|---|---|
| Accueil SweetSpace : bannière à photos défilantes et recherche rapide, « Trouver la perle rare », cinq sections de biens (opportunités, prestige, location, bureaux et commerces, terrains), « Vendre ou louer », « Journée de l'Immobilier » | ✅ |
| En-tête (transparent sur la bannière, menu mobile) et pied de page SweetSpace sur tout le site public | ✅ |
| Déconnexion : bouton « Se déconnecter » dans l'en-tête (ordinateur et mobile) et dans Mon espace ; « Accès professionnel » toujours dans le pied de page ; un client connecté qui ouvre la connexion pro (ou l'inverse) se voit proposer de se déconnecter au lieu d'être renvoyé vers son espace | ✅ |
| Présentation (dont mentions légales) et Contact | ✅ |
| Catalogue avec filtres et pagination | ✅ |
| Fiche d'un bien (inspirée de Newkey) : fil d'Ariane, galerie avec miniatures et plein écran, caractéristiques essentielles, rubriques Description / Détails / Localisation (plan), contact de l'agence (appel, WhatsApp), demande de visite pour un client connecté, biens similaires | ✅ |
| Connexion, inscription | ✅ |
| Mon espace : onglets Mes visites, Mes contrats, Mes paiements, Mon profil ; la rubrique choisie (et ses détails) s'affiche sous les onglets, sans lien « Retour à mon espace » | ✅ |
| Mon profil (identité et mot de passe) | ✅ |
| Mes visites : liste, détail, modification et annulation d'une demande, annulation d'une visite planifiée | ✅ |
| Mes contrats : liste, détail, échéancier de mes loyers ou paiement du prix d'une vente, liens vers les reçus | ✅ |
| Mes paiements : historique et reçus imprimables | ✅ |

### Back-office (agents et administrateurs, `/espace-pro`)
| Page | État |
|---|---|
| Connexion pro | ✅ |
| Tableau de bord : indicateurs, graphiques (statuts, vente/location, villes, annonces et visites par mois avec filtre de période), cartes des villes | ✅ |
| Biens : liste, détail, création, modification | ✅ |
| Propriétaires : liste, détail, création, modification, classement | ✅ |
| Utilisateurs (ADMIN seulement) : mot de passe saisi à la création, puis réinitialisation seulement | ✅ |
| Mon profil (`/espace-pro/profil`, lien dans le menu) : identité et mot de passe | ✅ |
| Clients : liste en lecture seule, lien vers l'historique des paiements de chaque client | 🟡 |
| Contrats : liste avec filtres, création et modification d'un brouillon (agent connecté uniquement, sans choix d'agent), détail | ✅ |
| Contrats : signature, fin, résiliation, suppression d'un brouillon | ✅ |
| Contrats : échéancier et encaissement des loyers (paiements partiels) | ✅ |
| Biens : contrats du bien et bouton « Établir un contrat » dans le détail | ✅ |
| Visites : agenda du jour, demandes en attente, liste filtrable, planification | ✅ |
| Visites : confirmation ou refus d'une demande, reprogrammation, clôture avec intérêt du client, annulation, compte rendu, suppression | ✅ |
| Biens : historique des visites et bouton « Planifier une visite » dans le détail | ✅ |
| Paiements : indicateurs sur une période (cartes), graphiques des encaissements par mois, du taux de recouvrement par mois, de l'état des échéances et des loyers par propriétaire ; impayés, prochaines échéances | ✅ |
| Paiements : journal filtrable, export CSV, reçu imprimable, correction par l'administrateur | ✅ |
| Contrats de vente : paiement du prix (paiements partiels) dans le détail du contrat | ✅ |

## Modifications en cours (non commitées)

### Avant le module Contrat
| Fichier | Contenu |
|---|---|
| `utilisateur/controller/ClientController.java` | endpoint `GET /api/clients` |
| `frontend/src/backoffice/pages/Clients.jsx` + `AppRouter.jsx` + `utilisateurService.js` | page « Clients » du back-office |
| `database/01-schema.sql` + `docker-compose.yml` | script de création du schéma, monté dans le conteneur MySQL |
| `demarrer.sh` + `README.md` | démarrage en une commande |

### Module Contrat (13/12/2026)

Backend, fichiers créés (`src/main/java/tn/com/agenceimmo/`) :
- `commun/entity/Compteur.java`, `commun/repository/CompteurRepository.java`, `commun/service/NumerotationService.java`
- `contrat/entity/` : `Contrat`, `ContratVente`, `ContratLocation`, `StatutContrat`, `ModePaiementVente`
- `contrat/dto/` : `ContratRequestDTO`, `ContratResponseDTO`, `ContratFiltreDTO`, `ActivationRequestDTO`, `TerminaisonRequestDTO`, `ResiliationRequestDTO`
- `contrat/repository/` : `ContratRepository`, `ContratSpecifications`
- `contrat/service/ContratService.java`
- `contrat/controller/` : `ContratController`, `MesContratsController`
- `paiement/entity/` : `PaiementLoyer`, `Encaissement`, `StatutPaiement`, `ModePaiementLoyer`
- `paiement/dto/` : `EcheanceResponseDTO`, `EcheancierDTO`, `EncaissementRequestDTO`
- `paiement/repository/PaiementLoyerRepository.java`, `paiement/service/PaiementService.java`, `paiement/controller/PaiementController.java`
- `src/test/java/tn/com/agenceimmo/contrat/ContratApiTest.java`

Backend, fichiers modifiés :
- `security/SecurityConfig.java` : création et modification des contrats réservées au rôle AGENT.
- `bien/service/BienService.java` : RG-B6 vérifie l'existence d'un contrat.
- `utilisateur/repository/UtilisateurRepository.java`, `utilisateur/service/UtilisateurService.java`, `utilisateur/controller/ClientController.java` : recherche `q` dans les clients.
- `src/main/resources/application.properties` : taux de commission.
- `database/01-schema.sql` : tables des contrats et des paiements.
- `README.md` : fonctionnalités, API, rôles, tests.

`SecurityConfig` : `POST /api/contrats` et `PUT /api/contrats/*` sont réservés au rôle AGENT. Le reste de `/api/contrats/**` et `/api/echeances/**` tombe dans la règle AGENT/ADMIN, et `/api/mon-espace/**` est déjà réservé au rôle CLIENT.

Frontend, fichiers créés (`frontend/src/`) :
- `services/contratService.js`
- `components/` : `BadgeContrat`, `BadgeEcheance`, `ConditionsContrat`, `Echeancier`, `SelecteurClient`, `TableauContrats`
- `backoffice/pages/contrats/` : `ContratsListe`, `ContratFormulaire`, `ContratDetail`
- `frontoffice/pages/` : `MesContrats`, `MonContrat`

Frontend, fichiers modifiés :
- `routes/AppRouter.jsx` : routes des contrats (back-office et espace client), à la place des pages « à venir ».
- `backoffice/pages/biens/BienDetail.jsx` : section « Contrats » et bouton « Établir un contrat ».
- `utils/format.js` : libellés (statuts, modes de paiement), formatage des montants et des mois, date du jour.
- `index.css` : couleurs des badges de contrat et d'échéance.

### Mots de passe et profil (13/12/2026)

Backend :
- Créé : `utilisateur/dto/MotDePasseRequestDTO.java`.
- Modifiés :
  - `utilisateur/service/UtilisateurService.java` : `reinitialiserMotDePasse`, `changerMotDePasse` ; `modifierCompte` ne touche plus au mot de passe.
  - `utilisateur/controller/UtilisateurController.java` : endpoint de réinitialisation.
  - `utilisateur/controller/ProfilController.java` : déplacé de `/api/mon-espace/profil` vers `/api/profil`, ouvert à tous les rôles, avec le changement de mot de passe.
  - `utilisateur/dto/CompteRequestDTO.java` : commentaire (mot de passe utilisé seulement à la création).
  - `security/SecurityConfig.java` : `/api/profil/**` accessible à tout utilisateur connecté.
  - `security/JwtService.java` : construction du cookie de session, déplacée depuis `AuthController` pour servir aussi au changement de mot de passe.
- Tests : `AuthApiTest` adapté, avec 2 tests ajoutés.

Frontend :
- `backoffice/pages/Utilisateurs.jsx` : plus de champ mot de passe à la modification ; bouton « Réinitialiser le mot de passe » avec confirmation.
- `frontoffice/pages/Profil.jsx` : formulaire « Changer mon mot de passe » (mot de passe actuel, nouveau, confirmation) ; page partagée avec l'espace pro.
- `routes/AppRouter.jsx`, `backoffice/layouts/AdminLayout.jsx` : page `/espace-pro/profil` et lien « Mon profil ».
- `services/utilisateurService.js` : nouvelles adresses du profil, réinitialisation.

### Photos des biens depuis l'ordinateur (13/12/2026)

Backend :
- Créés : `bien/service/StockagePhotoService.java`, `bien/controller/PhotoController.java`.
- Modifiés :
  - `bien/service/BienService.java` : ajout d'une photo envoyée, suppression des fichiers ;
  - `bien/controller/BienController.java` : endpoint `/{id}/photos/fichier` ;
  - `security/SecurityConfig.java` : `GET /api/photos/*` public ;
  - `commun/exception/GestionnaireErreurs.java` : message clair pour un fichier trop gros ;
  - `application.properties` : dossier et taille maximale ;
  - `.gitignore` : dossier `uploads/`.
- Test ajouté dans `BienApiTest`.

Frontend :
- `backoffice/pages/biens/BienDetail.jsx` : formulaire « Photo depuis l'ordinateur », en plus de l'ajout par URL.
- `services/api.js` : envoi d'un `FormData`, fonction `urlPhoto` (adresse complète d'une photo servie par le backend).
- `services/bienService.js` : `envoyerPhoto`.
- `frontoffice/pages/BienDetails.jsx`, `frontoffice/components/CartesBiens.jsx` : affichage via `urlPhoto`.

### Module Visite (13/12/2026)

Point de départ : les fichiers du commit `030bb35` (branche `feature/gestion-visites`), recopiés puis complétés. La branche elle-même n'a pas été fusionnée.

Backend :
- Repris et modifiés :
  - `visite/entity/Visite.java`, `StatutVisite.java` : demandes des clients, agent facultatif, statuts `DEMANDEE` et `REFUSEE` ;
  - `visite/dto/VisiteRequestDTO.java` (agent facultatif), `VisiteResponseDTO.java` (vue client, contacts, origine), `VisiteFiltreDTO.java` ;
  - `visite/repository/VisiteRepository.java`, `VisiteSpecifications.java` : chevauchements limités aux visites planifiées ou effectuées, requêtes de l'espace client, visibilité d'un agent ;
  - `visite/service/VisiteService.java` : confirmation, refus, demande, modification et annulation par le client, agent désigné selon le rôle ;
  - `visite/controller/VisiteController.java` : `/confirmation` et `/refus`.
- Repris sans changement : `ClotureRequestDTO`, `CommentaireRequestDTO`, `AgendaDTO`, `VisitesParBienEtMoisDTO`.
- Créés :
  - `visite/controller/MesVisitesController.java` ;
  - `visite/dto/DemandeVisiteRequestDTO.java`, `ConfirmationRequestDTO.java`, `MotifRequestDTO.java` (remplace `AnnulationRequestDTO`) ;
  - `database/migrations/2026-12-13-visites-demandes.sql`.
- Modifiés : `bien/service/BienService.java` (RG-B6) et `database/01-schema.sql` (table `visite`).
- Tests : `VisiteApiTest` (10 tests).

Frontend :
- Créés :
  - `services/visiteService.js` ;
  - `components/TableauVisites.jsx`, `BadgeVisite.jsx`, `ChampAgent.jsx` ;
  - `backoffice/pages/visites/VisitesListe.jsx`, `VisiteDetail.jsx`, `VisiteFormulaire.jsx` ;
  - `frontoffice/pages/MesVisites.jsx`, `MaVisite.jsx`.
- Modifiés :
  - `routes/AppRouter.jsx` ;
  - `backoffice/pages/biens/BienDetail.jsx` ;
  - `frontoffice/pages/BienDetails.jsx`, `MonEspace.jsx` ;
  - `utils/format.js`, `index.css`.

### Module Paiement (13/12/2026)

Conservé : `PaiementLoyer`, la génération et l'annulation des échéances, l'échéancier et l'encaissement partiel (même règles, nouvelle route).

Backend :
- Créés :
  - `paiement/repository/EncaissementRepository.java`, `PaiementSpecifications.java` ;
  - `paiement/service/SuiviPaiementService.java` (listes, journal, CSV, statistiques), `TacheRetardsLoyers.java` (RG-L3) ;
  - `paiement/controller/MesPaiementsController.java` ;
  - `paiement/dto/` : `ContexteContratDTO`, `EcheanceListeDTO`, `EcheanceDetailDTO`, `PaiementDTO`, `RecuDTO`, `SituationVenteDTO`, `CorrectionRequestDTO`, `EcheanceFiltreDTO`, `JournalFiltreDTO`, `StatistiquesPaiementsDTO` ;
  - `configuration/PlanificationConfig.java` (`@EnableScheduling`) ;
  - `database/migrations/2026-12-13-paiements-ventes.sql`.
- Modifiés :
  - `paiement/entity/Encaissement.java` (contrat, échéance facultative, correction) et `PaiementLoyer.java` (`actualiserStatut`) ;
  - `paiement/repository/PaiementLoyerRepository.java` ;
  - `paiement/service/PaiementService.java` (ventes, reçus, corrections, retards) ;
  - `paiement/controller/PaiementController.java` ;
  - `paiement/dto/EcheanceResponseDTO.java` ;
  - `contrat/controller/MesContratsController.java` (`/paiements-vente`) ;
  - `security/SecurityConfig.java` (correction réservée à l'administrateur) ;
  - `database/01-schema.sql` (table `encaissement`).
- Tests :
  - créé : `PaiementApiTest` (5 tests) ;
  - `ContratApiTest` : nouvelle route, et échéances passées désormais `EN_RETARD` ;
  - `ApiTest` : comparaison des montants quelle que soit leur échelle (`vaut`).

Frontend :
- Créés :
  - `services/paiementService.js` ;
  - `components/FormulairePaiement.jsx`, `SituationVente.jsx`, `TableauPaiements.jsx`, `TableauEcheances.jsx`, `Recu.jsx` ;
  - `backoffice/pages/paiements/Paiements.jsx`, `JournalPaiements.jsx`, `RecuPaiement.jsx` ;
  - `frontoffice/pages/MesPaiements.jsx`, `MonRecu.jsx`.
- Modifiés :
  - `services/api.js`, `services/contratService.js` (l'encaissement passe dans `paiementService`) ;
  - `components/Echeancier.jsx`, `BadgeEcheance.jsx` ;
  - `backoffice/pages/contrats/ContratDetail.jsx`, `backoffice/pages/Clients.jsx` ;
  - `frontoffice/pages/MonContrat.jsx`, `MonEspace.jsx` ;
  - `routes/AppRouter.jsx`, `utils/format.js`, `index.css` (dont l'impression des reçus).
- `components/PageAVenir.jsx` n'est plus utilisé par aucune route ; il est conservé.

### Page d'accueil SweetSpace (13/12/2026)

L'agence s'appelle **SweetSpace**. L'accueil reprend la mise en page de darcomtunisia.com (structure, couleurs `#194776` et `#07a9e4`, polices Playfair Display, Inter et Lora, cartes, sections, effets de survol), relevée dans le code de ce site. Le nom, les coordonnées, les textes institutionnels et les photos de Darcom ne sont pas repris.

Décisions de l'utilisateur :
- ajouter au bien les salles de bain, les équipements et les mises en avant ;
- données de démonstration dans un script séparé, lancé à la main ;
- photos libres de droits (Pexels), sources notées ;
- créer les pages Présentation et Contact ; « Projets en cours » et « Blog » sont retirés du menu.

Comportement :
- menu : Accueil, Présentation, Location, Vente, Terrains, Contact, plus le bouton Connexion ou Mon espace ;
- « Voir plus » ouvre le catalogue filtré, avec un titre adapté ;
- une carte ouvre la fiche du bien ;
- « Nous Contacter » ouvre la page Contact, « Réserver un rendez-vous » descend à la Journée de l'Immobilier, « Réserver mon rendez-vous » ouvre un email à l'agence (il n'existe pas de prise de rendez-vous hors visite d'un bien) ;
- les régions du pied de page ouvrent le catalogue filtré par ville.

Fichiers :
- Backend :
  - créé : `bien/entity/Equipement.java` ;
  - modifiés : `Bien`, `BienRequestDTO`, `BienResponseDTO`, `CatalogueBienDTO`, `BienFiltreDTO`, `BienSpecifications`, `BienService`, `CatalogueService` ;
  - `database/01-schema.sql` : colonnes `nombre_salles_bain`, `opportunite`, `prestige` et table `bien_equipement`. Pas de migration : Hibernate ajoute lui-même ces colonnes et cette table à une base existante ;
  - test : `BienApiTest.equipementsEtMisesEnAvantDansLeCatalogue`.
- Données de démonstration : `database/demo/biens-demo.sql`, `charger-demo.sh`, `photos/` (14 biens `DEMO-2026-00xx`, un propriétaire fictif). Chargées sur la base locale.
- Frontend :
  - créés : `frontoffice/vitrine.css`, `frontoffice/components/Logo.jsx`, `frontoffice/pages/Presentation.jsx`, `Contact.jsx`, `components/Icone.jsx` (icônes SVG, sans dépendance), `utils/agence.js` (identité et coordonnées de l'agence), `public/favicon.svg`, `public/images/accueil/` (4 photos et leurs sources) ;
  - modifiés : `frontoffice/layouts/ClientLayout.jsx`, `frontoffice/components/CartesBiens.jsx`, `frontoffice/pages/Home.jsx`, `Catalogue.jsx`, `BienDetails.jsx`, `backoffice/pages/biens/BienFormulaire.jsx`, `BienDetail.jsx`, `backoffice/layouts/AdminLayout.jsx` et `components/Recu.jsx` (nom SweetSpace), `routes/AppRouter.jsx`, `utils/format.js`, `index.css`, `index.html` (titre, polices, icône).

Vérifications : build OK, 52 tests OK, pages capturées avec Chrome sans interface en largeur ordinateur (1440 px) et mobile (390 px).

### Fiche d'un bien (13/12/2026)

Page `/biens/:id`, construite sur le modèle de la fiche Newkey fournie, dans le style SweetSpace. Aucun changement du backend : `CatalogueBienDTO` contient déjà tout ce qui est public.

Ce qui est affiché, et d'où viennent les données :
- **Présentation** : fil d'Ariane (Accueil › Vente/Location › ville › titre), type, transaction, référence, mises en avant, titre, ville, agence (SweetSpace : le bien n'a pas d'agent attitré), prix.
- **Galerie** : photos du bien, flèches, compteur, miniatures, visionneuse plein écran (`<dialog>`, Échap et flèches du clavier).
- **Caractéristiques essentielles** et **Détails** : superficie (« surface habitable », ou « surface du terrain » pour un terrain), chambres, pièces, salles de bain, étage, usage (déduit du type de bien), statut, date de mise en ligne. Les valeurs absentes ne sont pas affichées.
- **Localisation** : ville et code postal, plan Google Maps de la ville. L'adresse exacte n'est pas publiée (le catalogue la masque volontairement) ; elle est communiquée à la visite.
- **Contact** : agence, adresse, téléphone, boutons Appeler et WhatsApp (message prérempli), réglés dans `utils/agence.js`.
- **Demande de visite** (décision de l'utilisateur : compte client obligatoire, pas de nouvelle entité) : nom, e-mail et téléphone repris du profil, date souhaitée, message prérempli avec la référence et le titre. La demande crée une visite `DEMANDEE` sur ce bien, visible dans « Demandes en attente » de l'espace pro. Après l'envoi, le client reste sur la fiche : un message « Demande soumise » s'affiche par-dessus la page (composant `MessageConfirmation`) ; il se ferme avec OK, Échap ou un clic n'importe où, et propose « Voir mes demandes » (`/mon-espace/visites`). Le formulaire est remis à zéro. Un visiteur est invité à se connecter ; un compte pro a un lien vers le bien dans l'espace pro.
- **Biens similaires** : même type et même offre d'abord, puis même offre, sans le bien affiché (3 cartes).

Champs non présents dans le modèle et donc non affichés : surface du terrain d'une maison ou villa, nombre d'étages de l'immeuble, suites, WC.

Fichiers :
- créés : `frontoffice/components/GaleriePhotos.jsx`, `MessageConfirmation.jsx` ;
- modifiés : `frontoffice/pages/BienDetails.jsx` (réécrit), `frontoffice/vitrine.css`, `frontoffice/components/CartesBiens.jsx`, `components/Icone.jsx`, `utils/agence.js` (numéro WhatsApp), `utils/format.js` (`nombre`, `prixCourt`) ;
- démonstration : 4 photos d'intérieur ajoutées à 4 biens ; `biens-demo.sql` ne supprime plus les biens au rechargement, il les met à jour, ce qui conserve leurs visites et contrats.

Vérifications : build OK ; captures Chrome sans interface en 1440 px et 390 px, visionneuse testée au clic et au clavier. Le formulaire vu par un client connecté n'a pas été capturé (pas de session de test).

### Refonte du tableau de bord (13/12/2026)

Le tableau de bord pro et la barre latérale reprennent l'identité du site public : jetons `--ss-*` de `vitrine.css`, désormais partagés avec `.pro`, polices Inter et Playfair Display, et logo SweetSpace. Aucune bibliothèque de graphiques n'est installée et les installations npm ont été refusées : les graphiques sont donc dessinés en SVG/HTML.

Backend : nouvel endpoint `GET /api/tableau-de-bord?mois=N` (N de 1 à 36, 12 par défaut ; lecture pour AGENT, ADMIN et DIRECTEUR), dans le paquet `tableaubord` (controller, service, dto). Il renvoie :
- les indicateurs : biens, biens disponibles, visites planifiées à venir, contrats actifs, clients ;
- la répartition des biens par statut, par ville et par offre ;
- les séries mensuelles des N derniers mois, les mois vides comptant 0 : biens mis en ligne (`dateMiseEnLigne`) et visites par statut (`dateHeure`).

Requêtes ajoutées : `BienRepository` (`countByStatut`, `compterParOffre`, `compterMisesEnLigneParMois`), `VisiteRepository` (`countByStatutAndDateHeureGreaterThanEqual`, `compterParMoisEtStatut`) et `ContratRepository.countByStatut`. Test : `TableauBordApiTest` (2 tests).

Frontend :
- `backoffice/pro.css` : barre latérale et tableau de bord ;
- `backoffice/components/Graphiques.jsx` : anneau, barre partagée, barres horizontales, courbe, colonnes empilées ;
- `backoffice/components/CartesVilles.jsx` ;
- `services/tableauBordService.js` ;
- `Dashboard.jsx` et `AdminLayout.jsx` sont réécrits, `Icone.jsx` a 5 nouvelles icônes ;
- dans `index.css`, les anciennes règles `.pro-menu` sont remplacées par `pro.css`.

Interactions :
- les cartes d'indicateurs, les parts de l'anneau, les segments vente/location, les barres et les cartes de villes mènent à la liste filtrée ;
- les graphiques mensuels ont une infobulle à la souris et au clavier (flèches) ;
- la légende des visites masque ou affiche un statut ;
- le filtre de période (3, 6, 12 ou 24 mois) est gardé dans l'URL ;
- les données de chaque graphique sont aussi lisibles dans un tableau (« Voir les données ») ;
- chargement en squelette, message d'erreur avec « Réessayer » et états vides.

Photos de villes : 9 photos de Wikimedia Commons sous licence CC BY ou CC BY-SA, dans `public/images/villes/`, avec les sources et les auteurs dans `SOURCES.md`. Une ville sans photo a une carte aux couleurs SweetSpace.

Vérifications : 55 tests backend OK, build OK, captures Chrome sans interface en 1440 px et 390 px, infobulles vérifiées.

### Page Paiements en graphiques (13/12/2026)

La page Paiements reprend la présentation du tableau de bord. Toutes les informations d'avant sont conservées :
- filtre Du / Au, qui actualise les indicateurs et les graphiques ;
- 6 cartes d'indicateurs : loyers dus, réglés, taux de recouvrement, loyers encaissés, ventes encaissées, impayés à ce jour avec leur nombre d'échéances ;
- encaissements par mois : colonnes groupées loyers / ventes ;
- loyers encaissés par propriétaire : barres horizontales, avec un lien vers chaque propriétaire ;
- sections Impayés et Prochaines échéances inchangées.

Chaque graphique garde son tableau sous « Voir les données ». Les cartes Loyers encaissés et Ventes encaissées ouvrent le journal filtré sur le type et la période ; le journal et l'export CSV ne changent pas.

Backend : l'endpoint existant `GET /api/paiements/statistiques` renvoie deux listes de plus, calculées sur les échéances dont la date tombe dans la période, comme les loyers dus :
- `echeancesParStatut` : pour chacun des 4 statuts réels (PAYE, PARTIEL, EN_ATTENTE, EN_RETARD), le nombre d'échéances, le montant dû et le montant payé ;
- `recouvrementParMois` : loyers dus, réglés et taux pour chaque mois d'échéance. C'est la même définition que le taux global ; le taux est null pour un mois sans échéance, et la courbe s'interrompt alors.

Requêtes ajoutées : `PaiementLoyerRepository.parStatutSurPeriode` et `totauxParMoisEcheance`. Le test `PaiementApiTest.statistiquesEtExportCsv` est complété.

Il n'existe pas de statut « Impayée » distinct :
- une échéance non réglée et passée est EN_RETARD, même partiellement payée ;
- une échéance non réglée et pas encore échue est EN_ATTENTE.

L'anneau montre donc ces 4 statuts : Réglées, Partielles (non échues), En attente (non échues), En retard (le sous-titre précise que les retards en partie réglés y sont comptés).

Frontend :
- composants partagés avec le tableau de bord : `Indicateur.jsx` et `CarteGraphique.jsx` ;
- `Graphiques.jsx` : nouveau `ColonnesGroupees` ; `Courbe` accepte les trous, un format d'axe et un maximum imposé (100 %) ; `BarresHorizontales` accepte un format de montant ;
- 2 icônes ajoutées.

Vérifications : 55 tests backend OK, build OK, captures Chrome sans interface.

## Reste à faire

1. **Clients** : terminer le module. Il manque le détail d'un client et éventuellement l'activation ou la désactivation, puis il faut commiter.
2. **Visites** (points du cahier des charges non traités) :
   - calendrier jour / semaine / mois avec glisser-déposer (FullCalendar) : l'écran actuel est une liste filtrable avec l'agenda du jour ;
   - taux de transformation des visites en contrats, biens sans visite depuis N jours, biens les plus visités ;
   - le endpoint de statistiques par bien et par mois existe, sans écran pour l'instant ;
   - aucune notification (email) au client quand sa demande est confirmée ou refusée : il le voit dans son espace.
3. **Paiements** (limites connues) :
   - le reçu est une page imprimable ; un PDF s'obtient avec « Enregistrer en PDF » du navigateur, il n'y a pas de génération PDF côté serveur ;
   - pas de rôle COMPTABLE ni DIRECTION : agents et administrateurs font leur travail ;
   - terminer une vente n'exige pas que le prix soit entièrement payé ; le reste à payer est affiché dans le contrat ;
   - une correction ne peut pas déplacer un paiement vers une autre échéance.
4. **Contrats** (points du cahier des charges non traités) :
   - option posée « pour ce client » : le statut RESERVE ne retient pas qui a posé l'option, donc n'importe quel client peut signer sur un bien réservé ;
   - statistiques : chiffre d'affaires des ventes, commissions cumulées par agent (à faire avec le dashboard) ;
   - le passage automatique d'une vente de ACTIF à TERMINE à la date de transfert n'est pas automatique : l'agent clique sur « Terminer ».
5. **Dashboard** : ajouter des indicateurs sur les visites (dont les visites du jour), les contrats et les paiements, et le différencier entre agent et administrateur.
6. **Site public SweetSpace** :
   - remplacer dans `frontend/src/utils/agence.js` les coordonnées d'exemple (adresse, téléphones, email), les dates et le lieu de la Journée de l'Immobilier, et renseigner les réseaux sociaux (aucune icône n'est affichée tant qu'ils sont vides) ;
   - pas de formulaire de contact enregistré en base : la page Contact propose email, téléphone et demande de visite ;
   - « Prix sur demande » n'existe pas : un bien a toujours un prix ou un loyer.
7. **Ménage** :
   - fichier `teste.txt` inutile à la racine ;
   - lignes commentées dans `application.properties` ;
   - `HELP.md` généré par Spring Initializr.

## Difficultés rencontrées

- **Énoncé ambigu sur les contrats actifs** : la demande parlait de « plusieurs contrats actifs ». Décision : un bien garde un seul contrat ACTIF (RG-K1), mais un client peut en avoir plusieurs.
- **Demandes de visite des clients** : le cahier des charges ne donne pas de compte aux clients, donc pas de demande de visite. Décisions :
  - une demande est une `Visite` au statut `DEMANDEE`, sans agent ;
  - elle n'occupe pas de créneau tant qu'elle n'est pas confirmée ;
  - l'agent qui la confirme en devient l'agent ;
  - l'administrateur désigne un agent.
- **Schéma existant** : `ddl-auto=update` ne modifie pas une colonne ENUM ni une colonne NOT NULL, d'où le script de migration.
- **Reçu et paiements partiels** : le modèle du cahier des charges ne permet qu'un reçu par échéance ; d'où l'entité `Encaissement` (voir plus haut).
- **Paiements de vente** : la demande les disait « associés au bien », alors que le cahier des charges n'en prévoit pas. Décision de l'utilisateur : les rattacher au contrat de vente.
- **Statut PARTIEL ou EN_RETARD** : le cahier des charges ne dit pas quel statut prend une échéance en partie réglée dont la date est dépassée. La règle RG-L3 (« non soldée après sa date ») l'emporte, et l'écran affiche « En retard (partiel) ».
- **Tests et filtrage des sorties** : une erreur de compilation des tests a d'abord été masquée par un filtre sur la sortie de Maven. La vérification finale a donc été faite sur la sortie complète.
- **Tests et identité de l'utilisateur** : les tests existants simulent un administrateur sans identifiant. Les opérations qui ont besoin de l'utilisateur connecté (agent par défaut d'un contrat, activation d'un compte) sont donc testées avec une authentification qui porte un `UtilisateurConnecte`.
- **Rôle COMPTABLE** (décision du 13/12/2026) : pas de rôle séparé, c'est l'agent qui enregistre et suit les paiements.
- **Rôle CLIENT** : ajouté au cahier des charges, pour l'espace client (inscription, demandes de visite, contrats et paiements).
- **`utilisateur.agent_id`** (décision du 13/12/2026) : le cahier prévoit une relation 1–1 facultative entre `Utilisateur` et `Agent`. L'héritage JOINED est gardé : la table `agent` partage la clé primaire de `utilisateur` (`agent.id` → `utilisateur.id`), ce qui donne la même relation 1–1 sans colonne `agent_id`.
- **Numéro de reçu** (décision du 13/12/2026) : `encaissement.numero_recu` est facultatif dans le modèle (colonne `NULL` autorisée, toujours unique), mais l'application en génère toujours un pour imprimer le reçu.
- **Date d'échéance des paiements** : elle existe déjà sur les échéances de loyer (`paiement_loyer.date_echeance`) ; rien n'est ajouté aux paiements de vente (décision du 13/12/2026).
- **Index (9.4)** : `paiement_loyer (statut, date_echeance)` remplace l'index sur `statut` seul ; index sur `utilisateur.nom` pour la recherche des clients. Migration : `database/migrations/2026-12-13-directeur-agents-index.sql` (rôle DIRECTEUR, table `directeur`, `agent.date_embauche`, numéro de reçu facultatif, index).
- **Données de démonstration** (13/12/2026) : `database/demo/activite-demo.sql`, chargé par `charger-demo.sh` après les biens : un agent, un directeur et un administrateur (mot de passe `demo2026`), 5 clients avec CIN, 5 propriétaires, 8 visites de tous statuts, 5 contrats (3 locations actives dont une finissant sous 30 jours, une vente active payée en deux fois, une vente en brouillon), 36 échéances et 17 paiements. Dates calculées à partir du jour du chargement ; numéros CTR/REC pris dans les mêmes compteurs que l'application ; relançable sans doublon. Chargé sur la base locale.
- **Écarts restants avec la section 9** : les critères de recherche du client (adresse, type, budget, villes, type de bien, surface) ne sont pas ajoutés (non demandés).
