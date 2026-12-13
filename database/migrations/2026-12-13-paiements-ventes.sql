-- =====================================================================
-- Migration d'une base existante : paiements des ventes et corrections (13/12/2026)
-- À exécuter une seule fois, AVANT de démarrer le nouveau backend, sur une base créée avant cette date.
-- Une base neuve n'en a pas besoin : 01-schema.sql contient déjà ces colonnes.
--
--   docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
--       < database/migrations/2026-12-13-paiements-ventes.sql
-- =====================================================================

-- Un paiement de vente n'a pas d'échéance ; chaque paiement porte son contrat
ALTER TABLE encaissement
    MODIFY paiement_loyer_id BIGINT DEFAULT NULL,
    ADD COLUMN contrat_id       BIGINT       DEFAULT NULL,
    ADD COLUMN date_correction  DATETIME(6)  DEFAULT NULL,
    ADD COLUMN motif_correction VARCHAR(500) DEFAULT NULL;

-- Les loyers déjà encaissés reprennent le contrat de leur échéance
UPDATE encaissement e JOIN paiement_loyer p ON p.id = e.paiement_loyer_id
SET e.contrat_id = p.contrat_location_id;

ALTER TABLE encaissement
    MODIFY contrat_id BIGINT NOT NULL,
    ADD KEY FK8s3ofabyworqic1dan97214fp (contrat_id),
    ADD KEY IDXi417mb4n7sml0ddko6brjlabv (date_paiement),
    ADD CONSTRAINT FK8s3ofabyworqic1dan97214fp FOREIGN KEY (contrat_id) REFERENCES contrat (id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_encaissement_correction CHECK (date_correction IS NULL OR motif_correction IS NOT NULL);

-- RG-L3 : les échéances déjà dépassées passent en retard (le backend le refait au démarrage et chaque nuit)
UPDATE paiement_loyer SET statut = 'EN_RETARD'
WHERE statut IN ('EN_ATTENTE', 'PARTIEL') AND date_echeance < CURDATE();
