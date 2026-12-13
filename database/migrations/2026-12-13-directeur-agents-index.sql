-- =====================================================================
-- Migration d'une base existante : rôle DIRECTEUR, date d'embauche des agents,
-- numéro de reçu facultatif, index du cahier des charges (13/12/2026)
-- À exécuter une seule fois sur une base créée avant cette date.
-- Une base neuve n'en a pas besoin : 01-schema.sql contient déjà ces changements.
-- (Hibernate « ddl-auto=update » ajoute tables, colonnes et index manquants, mais ne modifie ni
--  la liste d'un ENUM ni le caractère obligatoire d'une colonne existante.)
--
--   docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
--       < database/migrations/2026-12-13-directeur-agents-index.sql
-- =====================================================================

-- Rôle DIRECTEUR (lecture seule sur l'espace pro)
ALTER TABLE utilisateur MODIFY role ENUM('ADMIN','AGENT','CLIENT','DIRECTEUR') NOT NULL;

CREATE TABLE IF NOT EXISTS directeur (
    id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FK_directeur_utilisateur FOREIGN KEY (id) REFERENCES utilisateur (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Date d'embauche de l'agent (exigée par l'API pour tout nouvel agent)
SET @existe = (SELECT COUNT(*) FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'agent' AND column_name = 'date_embauche');
SET @sql = IF(@existe = 0, 'ALTER TABLE agent ADD COLUMN date_embauche DATE DEFAULT NULL', 'DO 0');
PREPARE requete FROM @sql; EXECUTE requete; DEALLOCATE PREPARE requete;

-- Numéro de reçu : toujours généré, mais facultatif dans le modèle
ALTER TABLE encaissement MODIFY numero_recu VARCHAR(14) DEFAULT NULL;

-- Index (9.4) : (statut, date_echeance) remplace l'index sur statut seul ; nom des utilisateurs
SET @existe = (SELECT COUNT(*) FROM information_schema.statistics
               WHERE table_schema = DATABASE() AND table_name = 'paiement_loyer' AND index_name = 'IDX9gqkou686sobce3f9wn1w57kd');
SET @sql = IF(@existe = 1, 'ALTER TABLE paiement_loyer DROP INDEX IDX9gqkou686sobce3f9wn1w57kd', 'DO 0');
PREPARE requete FROM @sql; EXECUTE requete; DEALLOCATE PREPARE requete;

SET @existe = (SELECT COUNT(*) FROM information_schema.statistics
               WHERE table_schema = DATABASE() AND table_name = 'paiement_loyer' AND index_name = 'IDX3a7fg1av4mjpmkeetl9jvd5ap');
SET @sql = IF(@existe = 0, 'CREATE INDEX IDX3a7fg1av4mjpmkeetl9jvd5ap ON paiement_loyer (statut, date_echeance)', 'DO 0');
PREPARE requete FROM @sql; EXECUTE requete; DEALLOCATE PREPARE requete;

SET @existe = (SELECT COUNT(*) FROM information_schema.statistics
               WHERE table_schema = DATABASE() AND table_name = 'utilisateur' AND index_name = 'IDXmvy8xn6o6erfw445tfsu9qqxb');
SET @sql = IF(@existe = 0, 'CREATE INDEX IDXmvy8xn6o6erfw445tfsu9qqxb ON utilisateur (nom)', 'DO 0');
PREPARE requete FROM @sql; EXECUTE requete; DEALLOCATE PREPARE requete;
