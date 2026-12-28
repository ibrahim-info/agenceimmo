-- =====================================================================
-- AgenceImmo : schéma de la base de données (MySQL 8.4)
--
-- Exécuté automatiquement par le conteneur MySQL (docker-compose.yml)
-- au premier démarrage, c'est-à-dire quand le volume mysql_data est vide.
--
-- Le schéma correspond aux entités JPA. Les noms des index et des clés
-- sont ceux générés par Hibernate : les conserver évite que
-- spring.jpa.hibernate.ddl-auto=update crée des doublons.
--
-- Contraintes du cahier des charges (section 9.3) :
--   - clés étrangères en ON DELETE RESTRICT (aucune suppression en cascade) ;
--   - montants et superficies strictement positifs ;
--   - durée d'une visite entre 15 et 180 minutes ;
--   - jour d'échéance d'un loyer entre 1 et 28, mois entre 1 et 12 ;
--   - montant payé d'une échéance jamais supérieur au montant dû.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS agence_immobiliere
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE agence_immobiliere;

-- ---------------------------------------------------------------------
-- Utilisateurs : héritage JOINED (une table commune + une table par rôle)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS utilisateur (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    date_creation     DATETIME(6)  NOT NULL,
    date_modification DATETIME(6)  NOT NULL,
    nom               VARCHAR(255) DEFAULT NULL,
    prenom            VARCHAR(255) DEFAULT NULL,
    email             VARCHAR(255) NOT NULL,
    telephone         VARCHAR(255) DEFAULT NULL,
    mot_de_passe      VARCHAR(255) DEFAULT NULL,         -- toujours haché (BCrypt)
    actif             BIT(1)       NOT NULL,
    role              ENUM('ADMIN','AGENT','CLIENT','DIRECTEUR') NOT NULL,
    version_session   INT          NOT NULL,             -- invalide les anciens jetons
    PRIMARY KEY (id),
    UNIQUE KEY UKrma38wvnqfaf66vvmi57c71lo (email),
    KEY IDXmvy8xn6o6erfw445tfsu9qqxb (nom)                 -- recherche des clients par nom
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS administrateur (
    id           BIGINT NOT NULL,
    numero_admin INT    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FKawt6kv01mreprfwbksw65mm8y FOREIGN KEY (id) REFERENCES utilisateur (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS agent (
    id            BIGINT       NOT NULL,
    matricule     VARCHAR(255) DEFAULT NULL,
    date_embauche DATE         DEFAULT NULL,              -- obligatoire pour un nouvel agent (vérifié par l'API)
    PRIMARY KEY (id),
    CONSTRAINT FKoqghuuphfog6kj5cwvmy9movn FOREIGN KEY (id) REFERENCES utilisateur (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Direction : lecture seule sur l'espace pro (un agent assure aussi le suivi des paiements : pas de rôle comptable)
CREATE TABLE IF NOT EXISTS directeur (
    id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FK_directeur_utilisateur FOREIGN KEY (id) REFERENCES utilisateur (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS client (
    id BIGINT NOT NULL,
    cin VARCHAR(8) DEFAULT NULL,  -- 8 chiffres, obligatoire à l'inscription (vérifié par l'API)
    PRIMARY KEY (id),
    UNIQUE KEY UK_client_cin (cin),
    CONSTRAINT FKod74ye6k4t6qnirp5a5a8bkm9 FOREIGN KEY (id) REFERENCES utilisateur (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Propriétaires (personne physique : CIN ; personne morale : matricule fiscal)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS proprietaire (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    date_creation     DATETIME(6)  NOT NULL,
    date_modification DATETIME(6)  NOT NULL,
    type_personne     ENUM('MORALE','PHYSIQUE') NOT NULL,
    nom               VARCHAR(255) DEFAULT NULL,
    prenom            VARCHAR(255) DEFAULT NULL,
    raison_sociale    VARCHAR(255) DEFAULT NULL,
    cin               VARCHAR(8)   DEFAULT NULL,
    matricule_fiscal  VARCHAR(30)  DEFAULT NULL,
    email             VARCHAR(255) DEFAULT NULL,
    telephone         VARCHAR(20)  NOT NULL,
    adresse           VARCHAR(255) DEFAULT NULL,
    date_inscription  DATE         NOT NULL,
    actif             BIT(1)       NOT NULL,             -- suppression logique
    PRIMARY KEY (id),
    UNIQUE KEY UKogm8abyx2e4ns1g9hgmyxn135 (cin),
    UNIQUE KEY UK86mfg4xubj9bq5d7yhf7s6hxh (email),
    UNIQUE KEY UKpm865ns11etfe0forpb4te02p (matricule_fiscal),
    KEY IDXh18bineexoco96ijw50w8gpur (nom)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Biens immobiliers
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bien (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    date_creation      DATETIME(6)   NOT NULL,
    date_modification  DATETIME(6)   NOT NULL,
    version            BIGINT        NOT NULL,           -- verrouillage optimiste
    reference          VARCHAR(14)   NOT NULL,           -- BIEN-AAAA-NNNN
    type_bien          ENUM('APPARTEMENT','BUREAU','LOCAL_COMMERCIAL','MAISON','TERRAIN','VILLA') NOT NULL,
    type_offre         ENUM('LOCATION','VENTE') NOT NULL,
    titre              VARCHAR(150)  NOT NULL,
    description        TEXT,
    adresse            VARCHAR(255)  DEFAULT NULL,
    ville              VARCHAR(255)  NOT NULL,
    code_postal        VARCHAR(4)    DEFAULT NULL,
    emplacement        VARCHAR(255)  DEFAULT NULL,       -- carte publique : quartier ou « latitude,longitude »
    superficie         DECIMAL(10,2) NOT NULL,           -- en m²
    nombre_pieces      INT           DEFAULT NULL,
    nombre_chambres    INT           DEFAULT NULL,
    etage              INT           DEFAULT NULL,
    nombre_salles_bain INT           DEFAULT NULL,
    opportunite        BIT(1)        NOT NULL DEFAULT b'0', -- mis en avant : « Meilleures Opportunités »
    prestige           BIT(1)        NOT NULL DEFAULT b'0', -- mis en avant : « Biens de prestige »
    prix_vente         DECIMAL(12,3) DEFAULT NULL,       -- TND, renseigné pour une VENTE
    loyer_mensuel      DECIMAL(12,3) DEFAULT NULL,       -- TND, renseigné pour une LOCATION
    statut             ENUM('DISPONIBLE','LOUE','RESERVE','RETIRE','VENDU') NOT NULL,
    date_mise_en_ligne DATE          NOT NULL,
    proprietaire_id    BIGINT        NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKmxykfh6jj0ohvy8mxfoue7gr4 (reference),
    -- Recherche multicritères (section 9.4)
    KEY IDXdfvhb05x1icisdeou16bv148y (ville),
    KEY IDXi8bc1nb1y7ikcw6eq39ok48xv (statut),
    KEY IDX6gv8o6mwu6hu2ftg1dndbj1aw (type_offre),
    KEY IDX8p0k6wdcq3ltqyqiyiqei9c6 (prix_vente),
    KEY IDXgis2apfeu04i12mgl17p2m883 (loyer_mensuel),
    KEY FKs3wdwbql596yx4bfkw5716jop (proprietaire_id),
    CONSTRAINT FKs3wdwbql596yx4bfkw5716jop FOREIGN KEY (proprietaire_id) REFERENCES proprietaire (id) ON DELETE RESTRICT,
    CONSTRAINT chk_bien_superficie    CHECK (superficie > 0),
    CONSTRAINT chk_bien_prix_vente    CHECK (prix_vente IS NULL OR prix_vente > 0),
    CONSTRAINT chk_bien_loyer_mensuel CHECK (loyer_mensuel IS NULL OR loyer_mensuel > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Photos d'un bien (10 au maximum, contrôlé par BienService)
CREATE TABLE IF NOT EXISTS bien_photo (
    bien_id BIGINT       NOT NULL,
    ordre   INT          NOT NULL,
    url     VARCHAR(500) NOT NULL,
    PRIMARY KEY (bien_id, ordre),
    CONSTRAINT FKkw8uj4l13gti5kc0lsjia31gp FOREIGN KEY (bien_id) REFERENCES bien (id) ON DELETE RESTRICT,
    CONSTRAINT bien_photo_chk_1 CHECK (ordre >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Équipements d'un bien (parking, jardin, piscine…)
CREATE TABLE IF NOT EXISTS bien_equipement (
    bien_id    BIGINT NOT NULL,
    equipement ENUM('ASCENSEUR','BALCON','CHAUFFAGE_CENTRAL','CLIMATISATION','CUISINE_EQUIPEE','GARAGE','GARDIENNAGE',
                    'JARDIN','MEUBLE','PARKING','PISCINE','TERRASSE','VUE_MER') NOT NULL,
    PRIMARY KEY (bien_id, equipement),
    CONSTRAINT FKg8bpaad3wuecb84i7lf2ow5qi FOREIGN KEY (bien_id) REFERENCES bien (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Dernier numéro de référence attribué par année (BIEN-AAAA-NNNN)
CREATE TABLE IF NOT EXISTS compteur_reference (
    annee          INT NOT NULL,
    dernier_numero INT NOT NULL,
    PRIMARY KEY (annee)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Visites
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS visite (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    date_creation       DATETIME(6)   NOT NULL,
    date_modification   DATETIME(6)   NOT NULL,
    bien_id             BIGINT        NOT NULL,
    client_id           BIGINT        NOT NULL,
    agent_id            BIGINT        DEFAULT NULL,         -- absent tant qu'une demande n'est pas confirmée
    date_heure          DATETIME(6)   NOT NULL,
    duree_minutes       INT           NOT NULL,
    statut              ENUM('ANNULEE','DEMANDEE','EFFECTUEE','PLANIFIEE','REFUSEE') NOT NULL,
    demandee_par_client BIT(1)        NOT NULL,             -- demande faite depuis l'espace client
    message_client      VARCHAR(1000) DEFAULT NULL,
    commentaire         TEXT,                               -- compte rendu de l'agent
    interesse           BIT(1)        DEFAULT NULL,         -- renseigné à la clôture
    motif_annulation    VARCHAR(255)  DEFAULT NULL,
    annulee_par_client  BIT(1)        NOT NULL,
    motif_refus         VARCHAR(255)  DEFAULT NULL,
    PRIMARY KEY (id),
    -- Détection des conflits et planning (section 9.4)
    KEY IDXjftabc26mekhdc65ndueejjjw (bien_id, date_heure),
    KEY IDXn9e07e0gbjcrwck0q54mavxg1 (agent_id, date_heure),
    KEY FK4ey5w6q3q67hs73b4iavx597n (client_id),
    CONSTRAINT FK5lx35bskdvbi5l4hr4yrisckd FOREIGN KEY (bien_id)   REFERENCES bien (id)   ON DELETE RESTRICT,
    CONSTRAINT FK4ey5w6q3q67hs73b4iavx597n FOREIGN KEY (client_id) REFERENCES client (id) ON DELETE RESTRICT,
    CONSTRAINT FK3cdxub92bib5y88k2035n599u FOREIGN KEY (agent_id)  REFERENCES agent (id)  ON DELETE RESTRICT,
    CONSTRAINT chk_visite_duree CHECK (duree_minutes BETWEEN 15 AND 180),
    -- Une visite planifiée ou effectuée a toujours un agent
    CONSTRAINT chk_visite_agent CHECK (agent_id IS NOT NULL OR statut IN ('DEMANDEE','REFUSEE','ANNULEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Numérotation annuelle des contrats (CTR-AAAA-NNNNN) et des reçus (REC-AAAA-NNNNN)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS compteur_numero (
    code           VARCHAR(20) NOT NULL,                 -- ex. CTR-2026
    dernier_numero INT         NOT NULL,
    PRIMARY KEY (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Contrats : héritage JOINED (une table commune + une table par type)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS contrat (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    date_creation     DATETIME(6)   NOT NULL,
    date_modification DATETIME(6)   NOT NULL,
    version           BIGINT        NOT NULL,            -- verrouillage optimiste
    numero            VARCHAR(14)   NOT NULL,            -- CTR-AAAA-NNNNN
    bien_id           BIGINT        NOT NULL,
    client_id         BIGINT        NOT NULL,
    agent_id          BIGINT        NOT NULL,
    date_signature    DATE          DEFAULT NULL,        -- renseignée à l'activation
    statut            ENUM('ACTIF','BROUILLON','RESILIE','TERMINE') NOT NULL,
    commission_agence DECIMAL(12,3) NOT NULL,            -- TND, calculée (RG-K6)
    observations      TEXT,
    PRIMARY KEY (id),
    UNIQUE KEY UKd1ln8xf4g9ild9htxayve3grs (numero),
    -- Contrat actif d'un bien (RG-K1), filtres de la liste
    KEY IDXrl5cf8653b0hgeb82pee51k9a (bien_id, statut),
    KEY IDXbds2t25hfvolm8qpcm2v4i9mo (statut),
    KEY IDXqqr3ihg0tq8itj76737s78jev (date_signature),
    KEY FK5vjsg4wxndna3ucgfkb0cxsnk (agent_id),
    KEY FKat9lypkckqib2kk4sj9u4iw9l (client_id),
    CONSTRAINT FKojtlvyaj58y9g1ha5g6qf066s FOREIGN KEY (bien_id)   REFERENCES bien (id)   ON DELETE RESTRICT,
    CONSTRAINT FKat9lypkckqib2kk4sj9u4iw9l FOREIGN KEY (client_id) REFERENCES client (id) ON DELETE RESTRICT,
    CONSTRAINT FK5vjsg4wxndna3ucgfkb0cxsnk FOREIGN KEY (agent_id)  REFERENCES agent (id)  ON DELETE RESTRICT,
    CONSTRAINT chk_contrat_commission CHECK (commission_agence >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS contrat_vente (
    id             BIGINT        NOT NULL,
    prix_convenu   DECIMAL(12,3) NOT NULL,               -- TND
    mode_paiement  ENUM('COMPTANT','CREDIT_BANCAIRE','ECHELONNE') NOT NULL,
    date_transfert DATE          DEFAULT NULL,           -- transfert de propriété
    PRIMARY KEY (id),
    CONSTRAINT FKmvhbatyq1h85l5tvcd533pppv FOREIGN KEY (id) REFERENCES contrat (id) ON DELETE RESTRICT,
    CONSTRAINT chk_vente_prix CHECK (prix_convenu > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS contrat_location (
    id                BIGINT        NOT NULL,
    loyer_mensuel     DECIMAL(12,3) NOT NULL,            -- TND
    caution           DECIMAL(12,3) NOT NULL,            -- TND
    date_debut        DATE          NOT NULL,
    date_fin          DATE          NOT NULL,
    duree_mois        INT           NOT NULL,            -- calculée à partir des dates
    jour_echeance     INT           NOT NULL,            -- jour du mois où le loyer est dû
    date_resiliation  DATE          DEFAULT NULL,        -- RG-K9
    motif_resiliation VARCHAR(500)  DEFAULT NULL,
    PRIMARY KEY (id),
    -- Locations arrivant à échéance (alerte de renouvellement)
    KEY IDX1tk1734unan39ye8hd7jfnqo2 (date_fin),
    CONSTRAINT FKfqlllh7p6vdjsmd5k56vnxirn FOREIGN KEY (id) REFERENCES contrat (id) ON DELETE RESTRICT,
    CONSTRAINT chk_location_loyer   CHECK (loyer_mensuel > 0),
    CONSTRAINT chk_location_caution CHECK (caution >= 0),
    CONSTRAINT chk_location_dates   CHECK (date_fin > date_debut),
    CONSTRAINT chk_location_duree   CHECK (duree_mois >= 1),
    CONSTRAINT chk_location_jour    CHECK (jour_echeance BETWEEN 1 AND 28)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Paiements des loyers : une échéance par contrat et par mois (RG-L2),
-- et un encaissement, avec son reçu, par règlement total ou partiel (RG-L4, RG-L6)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS paiement_loyer (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    date_creation       DATETIME(6)   NOT NULL,
    date_modification   DATETIME(6)   NOT NULL,
    version             BIGINT        NOT NULL,          -- verrouillage optimiste
    contrat_location_id BIGINT        NOT NULL,
    mois                INT           NOT NULL,
    annee               INT           NOT NULL,
    montant_du          DECIMAL(12,3) NOT NULL,          -- TND, loyer mensuel du contrat
    montant_paye        DECIMAL(12,3) NOT NULL,          -- TND, total des encaissements
    date_echeance       DATE          NOT NULL,
    date_paiement       DATE          DEFAULT NULL,      -- dernier encaissement
    statut              ENUM('EN_ATTENTE','EN_RETARD','PARTIEL','PAYE') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK51c7toe7nvdu42pxxs4rqjqea (contrat_location_id, mois, annee),
    KEY IDX3a7fg1av4mjpmkeetl9jvd5ap (statut, date_echeance), -- impayés et échéances proches
    KEY IDX3upkjeo0y6x8lgxybh6evd3o7 (date_echeance),
    CONSTRAINT FKp6x4yocnqmnt743m8xt2dajro FOREIGN KEY (contrat_location_id) REFERENCES contrat_location (id) ON DELETE RESTRICT,
    CONSTRAINT chk_paiement_mois    CHECK (mois BETWEEN 1 AND 12),
    CONSTRAINT chk_paiement_montant CHECK (montant_du > 0 AND montant_paye >= 0 AND montant_paye <= montant_du)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS encaissement (
    -- Paiement reçu : loyer (contrat de location + échéance) ou vente (contrat de vente seul)
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    date_creation     DATETIME(6)   NOT NULL,
    date_modification DATETIME(6)   NOT NULL,
    contrat_id        BIGINT        NOT NULL,
    paiement_loyer_id BIGINT        DEFAULT NULL,         -- échéance réglée, pour un loyer
    numero_recu       VARCHAR(14)   DEFAULT NULL,        -- REC-AAAA-NNNNN, toujours généré par l'application
    montant           DECIMAL(12,3) NOT NULL,            -- TND
    date_paiement     DATE          NOT NULL,
    mode_paiement     ENUM('CHEQUE','ESPECES','VIREMENT') NOT NULL,
    observation       VARCHAR(500)  DEFAULT NULL,
    date_correction   DATETIME(6)   DEFAULT NULL,         -- RG-L7 : correction par un administrateur
    motif_correction  VARCHAR(500)  DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK5yy17by42dw90ah7j2xax12eg (numero_recu),
    KEY FK3iatlkfbjjf4m3m5lwnjf8ox9 (paiement_loyer_id),
    KEY FK8s3ofabyworqic1dan97214fp (contrat_id),
    KEY IDXi417mb4n7sml0ddko6brjlabv (date_paiement),      -- journal et totaux par période
    CONSTRAINT FK8s3ofabyworqic1dan97214fp FOREIGN KEY (contrat_id) REFERENCES contrat (id) ON DELETE RESTRICT,
    CONSTRAINT FK3iatlkfbjjf4m3m5lwnjf8ox9 FOREIGN KEY (paiement_loyer_id) REFERENCES paiement_loyer (id) ON DELETE RESTRICT,
    CONSTRAINT chk_encaissement_montant CHECK (montant > 0),
    CONSTRAINT chk_encaissement_correction CHECK (date_correction IS NULL OR motif_correction IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Actualités et événements rédigés par le personnel, affichés sur la page d'accueil
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS actualite (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    date_creation     DATETIME(6)  NOT NULL,
    date_modification DATETIME(6)  NOT NULL,
    type              ENUM('ACTUALITE','EVENEMENT') NOT NULL,
    titre             VARCHAR(150) NOT NULL,
    texte             TEXT         NOT NULL,
    date_debut        DATE         DEFAULT NULL,          -- événement seulement
    date_fin          DATE         DEFAULT NULL,          -- vide : un seul jour
    lieu              VARCHAR(255) DEFAULT NULL,
    infos_pratiques   VARCHAR(255) DEFAULT NULL,
    publiee           BIT(1)       NOT NULL,              -- faux : brouillon
    PRIMARY KEY (id),
    CONSTRAINT chk_actualite_dates CHECK (date_fin IS NULL OR date_fin >= date_debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
