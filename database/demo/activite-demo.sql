-- =====================================================================
-- Jeu de démonstration de l'activité de l'agence (à charger APRÈS biens-demo.sql)
--   - un compte par rôle de l'espace pro : agent, directeur, administrateur ;
--   - 5 clients, 5 propriétaires (4 particuliers + la société de démonstration) ;
--   - 8 visites (effectuées, planifiées, demandée, annulée, refusée) ;
--   - 5 contrats (3 locations actives, 1 vente active, 1 vente en brouillon) ;
--   - les échéances des locations et 17 paiements (loyers et vente), avec leurs reçus.
-- Les dates sont calculées à partir du jour du chargement : la démonstration reste réaliste.
-- Lancé à la main par database/demo/charger-demo.sh (jamais automatiquement).
-- Relançable : comptes et propriétaires sont créés s'ils manquent ; l'activité (visites,
-- contrats, paiements) n'est créée qu'une fois, et seulement si les biens concernés sont libres.
--
-- Mot de passe de tous les comptes de démonstration : demo2026
-- =====================================================================

SET NAMES utf8mb4;

-- BCrypt de « demo2026 »
SET @mdp = '$2a$10$wHa.hNdS3Kw4sYJXdbaZ0efOgagN0o0t.zdgbuDJtIccssKKF4WIe';

-- ------------------------------------------------------------------ Comptes (créés s'ils manquent)

CREATE TEMPORARY TABLE demo_compte (
    email VARCHAR(255), prenom VARCHAR(255), nom VARCHAR(255), telephone VARCHAR(20), role VARCHAR(10),
    cin VARCHAR(8), matricule VARCHAR(20), embauche DATE
);
INSERT INTO demo_compte VALUES
('agent@sweetspace.test',     'Sami',   'Ben Ammar', '22 100 200', 'AGENT',     NULL, 'AG-001', '2023-03-01'),
('directeur@sweetspace.test', 'Leila',  'Bouaziz',   '22 100 300', 'DIRECTEUR', NULL, NULL, NULL),
('admin@sweetspace.test',     'Nabil',  'Chaabane',  '22 100 400', 'ADMIN',     NULL, NULL, NULL),
('amira@client.test',         'Amira',  'Ben Salah', '98 111 222', 'CLIENT', '09876543', NULL, NULL),
('youssef@client.test',       'Youssef','Trabelsi',  '98 222 333', 'CLIENT', '08123456', NULL, NULL),
('mariem@client.test',        'Mariem', 'Jaziri',    '98 333 444', 'CLIENT', '07234567', NULL, NULL),
('karim@client.test',         'Karim',  'Mansouri',  '98 444 555', 'CLIENT', '06345678', NULL, NULL),
('salma@client.test',         'Salma',  'Gharbi',    '98 555 666', 'CLIENT', '05456789', NULL, NULL);

-- Un CIN déjà pris par un autre compte n'est pas réutilisé
DELETE d FROM demo_compte d JOIN client c ON c.cin = d.cin
    JOIN utilisateur u ON u.id = c.id WHERE u.email <> d.email;

INSERT INTO utilisateur (date_creation, date_modification, nom, prenom, email, telephone, mot_de_passe, actif,
                         role, version_session)
SELECT NOW(6), NOW(6), d.nom, d.prenom, d.email, d.telephone, @mdp, b'1', d.role, 0
FROM demo_compte d WHERE NOT EXISTS (SELECT 1 FROM utilisateur u WHERE u.email = d.email);

INSERT INTO agent (id, matricule, date_embauche)
SELECT u.id, d.matricule, d.embauche FROM demo_compte d JOIN utilisateur u ON u.email = d.email
WHERE d.role = 'AGENT' AND NOT EXISTS (SELECT 1 FROM agent a WHERE a.id = u.id);
INSERT INTO directeur (id)
SELECT u.id FROM demo_compte d JOIN utilisateur u ON u.email = d.email
WHERE d.role = 'DIRECTEUR' AND NOT EXISTS (SELECT 1 FROM directeur x WHERE x.id = u.id);
INSERT INTO administrateur (id, numero_admin)
SELECT u.id, 0 FROM demo_compte d JOIN utilisateur u ON u.email = d.email
WHERE d.role = 'ADMIN' AND NOT EXISTS (SELECT 1 FROM administrateur x WHERE x.id = u.id);
INSERT INTO client (id, cin)
SELECT u.id, d.cin FROM demo_compte d JOIN utilisateur u ON u.email = d.email
WHERE d.role = 'CLIENT' AND NOT EXISTS (SELECT 1 FROM client x WHERE x.id = u.id);

-- ------------------------------------------------------------------ Propriétaires (créés s'ils manquent)

INSERT INTO proprietaire (date_creation, date_modification, type_personne, nom, prenom, cin, email, telephone,
                          adresse, date_inscription, actif)
SELECT NOW(6), NOW(6), 'PHYSIQUE', n.nom, n.prenom, n.cin, n.email, n.telephone, n.adresse,
       CURDATE() - INTERVAL n.jours DAY, b'1'
FROM (
    SELECT 'Hamdi' nom, 'Mohamed' prenom, '04567891' cin, 'mohamed.hamdi@proprio.test' email,
           '97 100 001' telephone, '12 rue de Marseille, Tunis' adresse, 400 jours
    UNION ALL SELECT 'Sassi', 'Ines', '03678912', 'ines.sassi@proprio.test', '97 100 002',
           '5 avenue Habib Bourguiba, La Marsa', 380
    UNION ALL SELECT 'Khelifi', 'Riadh', '02789123', 'riadh.khelifi@proprio.test', '97 100 003',
           '30 rue du Lac Léman, Les Berges du Lac', 365
    UNION ALL SELECT 'Dridi', 'Sonia', '01891234', 'sonia.dridi@proprio.test', '97 100 004',
           '8 rue Ibn Khaldoun, Ariana', 300
) n
WHERE NOT EXISTS (SELECT 1 FROM proprietaire p WHERE p.cin = n.cin OR p.email = n.email);

-- Répartition des biens de démonstration entre les propriétaires
UPDATE bien b JOIN proprietaire p ON p.cin = '04567891'
    SET b.proprietaire_id = p.id WHERE b.reference IN ('DEMO-2026-0001', 'DEMO-2026-0002', 'DEMO-2026-0003');
UPDATE bien b JOIN proprietaire p ON p.cin = '03678912'
    SET b.proprietaire_id = p.id WHERE b.reference IN ('DEMO-2026-0007', 'DEMO-2026-0008');
UPDATE bien b JOIN proprietaire p ON p.cin = '02789123'
    SET b.proprietaire_id = p.id WHERE b.reference IN ('DEMO-2026-0009', 'DEMO-2026-0010', 'DEMO-2026-0011');
UPDATE bien b JOIN proprietaire p ON p.cin = '01891234'
    SET b.proprietaire_id = p.id WHERE b.reference IN ('DEMO-2026-0005', 'DEMO-2026-0006');

-- ------------------------------------------------------------------ Outils

DROP PROCEDURE IF EXISTS demo_numero;
DROP PROCEDURE IF EXISTS demo_encaissement;
DROP PROCEDURE IF EXISTS demo_location;
DROP PROCEDURE IF EXISTS demo_activite;

DELIMITER //

-- Même numérotation que l'application (NumerotationService) : PREFIXE-AAAA-NNNNN
CREATE PROCEDURE demo_numero(IN p_prefixe VARCHAR(3), OUT p_numero VARCHAR(14))
BEGIN
    DECLARE v_code VARCHAR(20) DEFAULT CONCAT(p_prefixe, '-', YEAR(CURDATE()));
    INSERT INTO compteur_numero (code, dernier_numero) VALUES (v_code, 1)
        ON DUPLICATE KEY UPDATE dernier_numero = dernier_numero + 1;
    SELECT CONCAT(v_code, '-', LPAD(c.dernier_numero, 5, '0')) INTO p_numero
    FROM compteur_numero c WHERE c.code = v_code;
END //

CREATE PROCEDURE demo_encaissement(IN p_contrat BIGINT, IN p_echeance BIGINT, IN p_montant DECIMAL(12,3),
                                   IN p_le DATE, IN p_mode VARCHAR(10), IN p_observation VARCHAR(500))
BEGIN
    DECLARE v_recu VARCHAR(14);
    CALL demo_numero('REC', v_recu);
    INSERT INTO encaissement (date_creation, date_modification, contrat_id, paiement_loyer_id, numero_recu, montant,
                              date_paiement, mode_paiement, observation)
    VALUES (NOW(6), NOW(6), p_contrat, p_echeance, v_recu, p_montant, p_le, p_mode, p_observation);
END //

-- Location signée, d'une durée de 12 mois à partir du 1er du mois « debut » ; loyer dû le 5.
-- Les « payes » premières échéances sont réglées, la suivante reçoit « partiel » (0 : rien).
CREATE PROCEDURE demo_location(IN p_ref VARCHAR(14), IN p_email VARCHAR(255), IN p_debut DATE, IN p_payes INT,
                               IN p_partiel DECIMAL(12,3), IN p_mode VARCHAR(10))
BEGIN
    DECLARE v_contrat BIGINT;
    DECLARE v_numero VARCHAR(14);
    DECLARE v_loyer DECIMAL(12,3);
    DECLARE i INT DEFAULT 0;
    DECLARE v_echeance DATE;
    DECLARE v_paye DECIMAL(12,3);

    SELECT loyer_mensuel INTO v_loyer FROM bien WHERE reference = p_ref;
    CALL demo_numero('CTR', v_numero);
    INSERT INTO contrat (date_creation, date_modification, version, numero, bien_id, client_id, agent_id,
                         date_signature, statut, commission_agence, observations)
    SELECT NOW(6), NOW(6), 0, v_numero, b.id, u.id, @agent, p_debut - INTERVAL 3 DAY, 'ACTIF', v_loyer,
           'Démonstration : bail d''habitation ou commercial signé en agence.'
    FROM bien b, utilisateur u WHERE b.reference = p_ref AND u.email = p_email;
    SET v_contrat = LAST_INSERT_ID();
    INSERT INTO contrat_location (id, loyer_mensuel, caution, date_debut, date_fin, duree_mois, jour_echeance)
    VALUES (v_contrat, v_loyer, v_loyer * 2, p_debut, p_debut + INTERVAL 12 MONTH - INTERVAL 1 DAY, 12, 5);
    UPDATE bien SET statut = 'LOUE', version = version + 1, date_modification = NOW(6) WHERE reference = p_ref;

    WHILE i < 12 DO
        SET v_echeance = p_debut + INTERVAL i MONTH + INTERVAL 4 DAY;
        SET v_paye = IF(i < p_payes, v_loyer, IF(i = p_payes, p_partiel, 0));
        -- Même règle que PaiementLoyer.actualiserStatut
        INSERT INTO paiement_loyer (date_creation, date_modification, version, contrat_location_id, mois, annee,
                                    montant_du, montant_paye, date_echeance, date_paiement, statut)
        VALUES (NOW(6), NOW(6), 0, v_contrat, MONTH(v_echeance), YEAR(v_echeance), v_loyer, v_paye, v_echeance,
                IF(v_paye > 0, v_echeance - INTERVAL 2 DAY, NULL),
                CASE WHEN v_paye = v_loyer THEN 'PAYE' WHEN v_echeance < CURDATE() THEN 'EN_RETARD'
                     WHEN v_paye > 0 THEN 'PARTIEL' ELSE 'EN_ATTENTE' END);
        IF v_paye > 0 THEN
            CALL demo_encaissement(v_contrat, LAST_INSERT_ID(), v_paye, v_echeance - INTERVAL 2 DAY, p_mode,
                                   IF(v_paye < v_loyer, 'Règlement partiel, le solde est attendu.', NULL));
        END IF;
        SET i = i + 1;
    END WHILE;
END //

CREATE PROCEDURE demo_activite()
activite: BEGIN
    DECLARE numero VARCHAR(14);
    DECLARE vente BIGINT;
    DECLARE debut_mois DATE DEFAULT CURDATE() - INTERVAL (DAY(CURDATE()) - 1) DAY;  -- 1er du mois courant

    IF EXISTS (SELECT 1 FROM contrat WHERE observations LIKE 'Démonstration%') THEN
        SELECT 'Activité de démonstration déjà chargée : rien à faire.' AS information;
        LEAVE activite;
    END IF;
    IF EXISTS (SELECT 1 FROM contrat c JOIN bien b ON b.id = c.bien_id
               WHERE b.reference IN ('DEMO-2026-0002', 'DEMO-2026-0003', 'DEMO-2026-0007', 'DEMO-2026-0008',
                                     'DEMO-2026-0009'))
       OR EXISTS (SELECT 1 FROM bien WHERE reference IN ('DEMO-2026-0002', 'DEMO-2026-0003', 'DEMO-2026-0007',
                                     'DEMO-2026-0008', 'DEMO-2026-0009') AND statut <> 'DISPONIBLE') THEN
        SELECT 'Des biens de démonstration ont déjà des contrats : activité non chargée.' AS information;
        LEAVE activite;
    END IF;

    SET @agent = (SELECT id FROM utilisateur WHERE email = 'agent@sweetspace.test');

    -- Visites : bien, client, agent (NULL pour une demande non confirmée), date, durée, statut, ...
    INSERT INTO visite (date_creation, date_modification, bien_id, client_id, agent_id, date_heure, duree_minutes,
                        statut, demandee_par_client, message_client, commentaire, interesse, motif_annulation,
                        annulee_par_client, motif_refus)
    SELECT NOW(6), NOW(6), b.id, u.id, IF(v.statut IN ('DEMANDEE', 'REFUSEE'), NULL, @agent),
           TIMESTAMP(CURDATE() + INTERVAL v.jours DAY, v.heure), v.duree, v.statut, v.par_client, v.message,
           v.commentaire, v.interesse, v.motif_annulation, v.annulee_par_client, v.motif_refus
    FROM (
        SELECT 'DEMO-2026-0007' ref, 'amira@client.test' email, -130 jours, '10:00' heure, 45 duree,
               'EFFECTUEE' statut, b'0' par_client, NULL message,
               'Cliente très intéressée, souhaite emménager rapidement.' commentaire, b'1' interesse,
               NULL motif_annulation, b'0' annulee_par_client, NULL motif_refus
        UNION ALL SELECT 'DEMO-2026-0002', 'karim@client.test', -40, '15:00', 60, 'EFFECTUEE', b'0', NULL,
               'Visite avec son notaire ; offre au prix proposée.', b'1', NULL, b'0', NULL
        UNION ALL SELECT 'DEMO-2026-0004', 'youssef@client.test', -10, '11:00', 60, 'EFFECTUEE', b'1',
               'Je souhaite voir la terrasse.', 'Bien jugé trop cher par le client.', b'0', NULL, b'0', NULL
        UNION ALL SELECT 'DEMO-2026-0001', 'salma@client.test', 3, '10:00', 45, 'PLANIFIEE', b'0', NULL,
               NULL, NULL, NULL, b'0', NULL
        UNION ALL SELECT 'DEMO-2026-0005', 'mariem@client.test', 5, '14:30', 60, 'PLANIFIEE', b'1',
               'Disponible en fin d''après-midi.', NULL, NULL, NULL, b'0', NULL
        UNION ALL SELECT 'DEMO-2026-0011', 'youssef@client.test', 7, '16:00', 30, 'DEMANDEE', b'1',
               'Le local conviendrait-il pour une boutique de vêtements ?', NULL, NULL, NULL, b'0', NULL
        UNION ALL SELECT 'DEMO-2026-0003', 'salma@client.test', -5, '09:30', 30, 'ANNULEE', b'1', NULL,
               NULL, NULL, 'Empêchement de dernière minute.', b'1', NULL
        UNION ALL SELECT 'DEMO-2026-0012', 'amira@client.test', 2, '17:00', 30, 'REFUSEE', b'1',
               'Visite possible le soir ?', NULL, NULL, NULL, b'0', 'Le terrain n''est pas accessible le soir.'
    ) v
    JOIN bien b ON b.reference = v.ref
    JOIN utilisateur u ON u.email = v.email;

    -- Locations : bail commencé il y a 4 mois (un loyer en partie réglé, puis en retard),
    -- il y a 1 mois (à jour) et il y a 11 mois (fin de bail dans moins de 30 jours, deux loyers en retard)
    CALL demo_location('DEMO-2026-0007', 'amira@client.test', debut_mois - INTERVAL 4 MONTH, 3, 1200, 'VIREMENT');
    CALL demo_location('DEMO-2026-0008', 'youssef@client.test', debut_mois - INTERVAL 1 MONTH, 1, 0, 'CHEQUE');
    CALL demo_location('DEMO-2026-0009', 'mariem@client.test', debut_mois - INTERVAL 11 MONTH, 9, 3000, 'ESPECES');

    -- Vente signée, payée en plusieurs fois
    CALL demo_numero('CTR', numero);
    INSERT INTO contrat (date_creation, date_modification, version, numero, bien_id, client_id, agent_id,
                         date_signature, statut, commission_agence, observations)
    SELECT NOW(6), NOW(6), 0, numero, b.id, u.id, @agent, CURDATE() - INTERVAL 20 DAY, 'ACTIF',
           ROUND(340000 * 0.03, 3), 'Démonstration : vente payée en plusieurs fois.'
    FROM bien b, utilisateur u WHERE b.reference = 'DEMO-2026-0002' AND u.email = 'karim@client.test';
    SET vente = LAST_INSERT_ID();
    INSERT INTO contrat_vente (id, prix_convenu, mode_paiement, date_transfert) VALUES (vente, 340000, 'ECHELONNE', NULL);
    UPDATE bien SET statut = 'VENDU', version = version + 1, date_modification = NOW(6)
        WHERE reference = 'DEMO-2026-0002';
    CALL demo_encaissement(vente, NULL, 100000, CURDATE() - INTERVAL 20 DAY, 'VIREMENT', 'Acompte à la signature.');
    CALL demo_encaissement(vente, NULL, 120000, CURDATE() - INTERVAL 5 DAY, 'CHEQUE', 'Deuxième versement.');

    -- Vente en brouillon : pas encore signée, le bien reste disponible
    CALL demo_numero('CTR', numero);
    INSERT INTO contrat (date_creation, date_modification, version, numero, bien_id, client_id, agent_id,
                         date_signature, statut, commission_agence, observations)
    SELECT NOW(6), NOW(6), 0, numero, b.id, u.id, @agent, NULL, 'BROUILLON', ROUND(305000 * 0.03, 3),
           'Démonstration : en attente de l''accord de crédit.'
    FROM bien b, utilisateur u WHERE b.reference = 'DEMO-2026-0003' AND u.email = 'salma@client.test';
    INSERT INTO contrat_vente (id, prix_convenu, mode_paiement, date_transfert)
    VALUES (LAST_INSERT_ID(), 305000, 'CREDIT_BANCAIRE', NULL);

    SELECT 'Activité de démonstration chargée.' AS information;
END //

DELIMITER ;

START TRANSACTION;
CALL demo_activite();
COMMIT;

DROP PROCEDURE demo_activite;
DROP PROCEDURE demo_location;
DROP PROCEDURE demo_encaissement;
DROP PROCEDURE demo_numero;
