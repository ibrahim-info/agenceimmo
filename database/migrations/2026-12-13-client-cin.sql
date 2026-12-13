-- =====================================================================
-- Migration d'une base existante : CIN du client (13/12/2026)
-- À exécuter une seule fois sur une base créée avant cette date.
-- Une base neuve n'en a pas besoin : 01-schema.sql contient déjà la colonne.
-- (Hibernate « ddl-auto=update » ajoute aussi la colonne au redémarrage du backend.)
-- La colonne reste facultative en base pour les comptes déjà inscrits :
-- l'API exige le CIN à l'inscription et à chaque modification du profil.
--
--   docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
--       < database/migrations/2026-12-13-client-cin.sql
-- =====================================================================

ALTER TABLE client
    ADD COLUMN cin VARCHAR(8) DEFAULT NULL,
    ADD UNIQUE KEY UK_client_cin (cin);
