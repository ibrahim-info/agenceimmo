-- =====================================================================
-- Migration d'une base existante : demandes de visite des clients (13/12/2026)
-- À exécuter une seule fois sur une base créée avant cette date.
-- Une base neuve n'en a pas besoin : 01-schema.sql contient déjà ces colonnes.
-- (Hibernate « ddl-auto=update » ajoute les colonnes manquantes, mais ne modifie ni
--  la liste d'un ENUM ni le caractère obligatoire d'une colonne existante.)
--
--   docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
--       < database/migrations/2026-12-13-visites-demandes.sql
-- =====================================================================

ALTER TABLE visite
    MODIFY agent_id BIGINT DEFAULT NULL,
    MODIFY statut ENUM('ANNULEE','DEMANDEE','EFFECTUEE','PLANIFIEE','REFUSEE') NOT NULL,
    ADD COLUMN demandee_par_client BIT(1)        NOT NULL DEFAULT b'0',
    ADD COLUMN message_client      VARCHAR(1000) DEFAULT NULL,
    ADD COLUMN annulee_par_client  BIT(1)        NOT NULL DEFAULT b'0',
    ADD COLUMN motif_refus         VARCHAR(255)  DEFAULT NULL;

-- Contraintes de 01-schema.sql absentes d'une table créée par Hibernate
ALTER TABLE visite
    ADD CONSTRAINT chk_visite_duree CHECK (duree_minutes BETWEEN 15 AND 180),
    ADD CONSTRAINT chk_visite_agent CHECK (agent_id IS NOT NULL OR statut IN ('DEMANDEE','REFUSEE','ANNULEE'));
