-- =====================================================================
-- Données de démonstration de la page d'accueil SweetSpace
-- Biens fictifs, inspirés des exemples de la demande, avec un propriétaire fictif.
-- Lancées à la main par database/demo/charger-demo.sh (jamais automatiquement).
-- Le script peut être relancé : les biens DEMO- existants sont mis à jour, jamais supprimés
-- (leurs visites et contrats sont conservés, ainsi que leur statut) ; photos et équipements sont rechargés.
-- Photos : Pexels (licence Pexels, usage libre), voir database/demo/photos/SOURCES.md
-- Leurs noms ont la forme d'un UUID, seule forme que le serveur accepte (StockagePhotoService).
-- =====================================================================

SET NAMES utf8mb4;

DELETE e FROM bien_equipement e JOIN bien b ON b.id = e.bien_id WHERE b.reference LIKE 'DEMO-%';
DELETE p FROM bien_photo p JOIN bien b ON b.id = p.bien_id WHERE b.reference LIKE 'DEMO-%';

INSERT INTO proprietaire (date_creation, date_modification, type_personne, raison_sociale, matricule_fiscal,
                          email, telephone, date_inscription, actif)
SELECT NOW(6), NOW(6), 'MORALE', 'Propriétaire de démonstration', 'DEMO-SWEETSPACE', 'demo@sweetspace.test',
       '70 000 000', CURDATE(), b'1'
WHERE NOT EXISTS (SELECT 1 FROM proprietaire WHERE matricule_fiscal = 'DEMO-SWEETSPACE');

SET @proprietaire = (SELECT id FROM proprietaire WHERE matricule_fiscal = 'DEMO-SWEETSPACE');

-- reference, type, offre, titre, ville, superficie, pièces, chambres, étage, salles de bain,
-- opportunité, prestige, prix de vente, loyer, mis en ligne il y a N jours, photo
CREATE TEMPORARY TABLE demo_bien (
    reference VARCHAR(14), type_bien VARCHAR(20), type_offre VARCHAR(10), titre VARCHAR(150), ville VARCHAR(255),
    superficie DECIMAL(10,2), pieces INT, chambres INT, etage INT, sdb INT, opportunite BIT(1), prestige BIT(1),
    prix DECIMAL(12,3), loyer DECIMAL(12,3), jours INT, photo VARCHAR(100), description TEXT
);

INSERT INTO demo_bien VALUES
('DEMO-2026-0001','APPARTEMENT','VENTE','Appartement S+3 de 174,31 m² à Cité Wahat – L''Aouina','Tunis',
 174.31,4,3,2,2,b'1',b'0',375000,NULL,1,'00000000-0000-4000-8000-000000000001.jpg',
 'Appartement S+3 lumineux dans une résidence calme de Cité Wahat, proche des commerces et des écoles.'),
('DEMO-2026-0002','APPARTEMENT','VENTE','Appartement S+3 à La Soukra – Dar Fadhal','Ariana',
 150,4,3,1,2,b'1',b'0',340000,NULL,2,'00000000-0000-4000-8000-000000000002.jpg',
 'Appartement S+3 dans une résidence sécurisée de Dar Fadhal, avec place de parking en sous-sol.'),
('DEMO-2026-0003','APPARTEMENT','VENTE','Appartement S+3 avec vue panoramique à El Menzah 5','Ariana',
 140,4,3,5,2,b'1',b'0',310000,NULL,3,'00000000-0000-4000-8000-000000000003.jpg',
 'Appartement S+3 au dernier étage, vue dégagée sur la ville, ascenseur et terrasse.'),
('DEMO-2026-0004','APPARTEMENT','VENTE','Penthouse somptueux aux Jardins de Carthage','Tunis',
 320,6,4,8,4,b'0',b'1',1450000,NULL,4,'00000000-0000-4000-8000-000000000004.jpg',
 'Penthouse de standing avec grande terrasse, finitions haut de gamme et vue dégagée.'),
('DEMO-2026-0005','VILLA','LOCATION','Villa majestueuse à louer au Lac 2','Tunis',
 600,8,5,NULL,5,b'0',b'1',NULL,12000,5,'00000000-0000-4000-8000-000000000005.jpg',
 'Villa d''exception sur deux niveaux, jardin paysager et piscine, quartier résidentiel du Lac 2.'),
('DEMO-2026-0006','VILLA','VENTE','Villa de prestige au Lac II','Tunis',
 750,9,6,NULL,6,b'0',b'1',3900000,NULL,6,'00000000-0000-4000-8000-000000000006.jpg',
 'Villa contemporaine avec piscine sur le toit, prestations de prestige et sécurité permanente.'),
('DEMO-2026-0007','APPARTEMENT','LOCATION','Appartement S+1 meublé aux Jardins de Carthage','Tunis',
 85,2,1,3,1,b'0',b'0',NULL,2400,7,'00000000-0000-4000-8000-000000000007.jpg',
 'Appartement S+1 entièrement meublé et équipé, prêt à vivre.'),
('DEMO-2026-0008','APPARTEMENT','LOCATION','Appartement S+3 à El Maalga – Marsa','La Marsa',
 160,4,3,2,2,b'0',b'0',NULL,2500,8,'00000000-0000-4000-8000-000000000008.jpg',
 'Appartement S+3 spacieux à deux pas de la plage, dans un quartier recherché de La Marsa.'),
('DEMO-2026-0009','LOCAL_COMMERCIAL','LOCATION','Local commercial de 56 m² aux Jardins de Carthage','Tunis',
 56,1,NULL,0,1,b'0',b'0',NULL,6000,9,'00000000-0000-4000-8000-000000000009.jpg',
 'Local commercial en rez-de-chaussée, belle vitrine sur une artère passante.'),
('DEMO-2026-0010','LOCAL_COMMERCIAL','LOCATION','Local commercial de 36 m² à Sidi Daoud','La Marsa',
 36,1,NULL,0,1,b'0',b'0',NULL,2000,10,'00000000-0000-4000-8000-000000000010.jpg',
 'Petit local commercial idéal pour un commerce de proximité.'),
('DEMO-2026-0011','LOCAL_COMMERCIAL','LOCATION','Local commercial de 274 m² aux Jardins de Carthage','Tunis',
 274,3,NULL,0,2,b'0',b'0',NULL,7500,11,'00000000-0000-4000-8000-000000000011.jpg',
 'Grand plateau commercial modulable, adapté à un showroom ou à des bureaux.'),
('DEMO-2026-0012','TERRAIN','VENTE','Deux lots de terrain à Chotrana 3','Ariana',
 834,NULL,NULL,NULL,NULL,b'0',b'0',417000,NULL,12,'00000000-0000-4000-8000-000000000012.jpg',
 'Deux lots de terrain constructibles dans une zone résidentielle en plein essor.'),
('DEMO-2026-0013','TERRAIN','VENTE','Terrain de 731 m² à Cité Ons, Sakiet Ezzit','Sfax',
 731,NULL,NULL,NULL,NULL,b'0',b'0',365000,NULL,13,'00000000-0000-4000-8000-000000000013.jpg',
 'Terrain titré de 731 m², accès facile, quartier calme.'),
('DEMO-2026-0014','TERRAIN','VENTE','Terrain de 500 m² à La Soukra','Ariana',
 500,NULL,NULL,NULL,NULL,b'0',b'0',500000,NULL,14,'00000000-0000-4000-8000-000000000014.jpg',
 'Terrain de 500 m² pour villa, dans un environnement verdoyant.');

INSERT INTO bien (date_creation, date_modification, version, reference, type_bien, type_offre, titre, description,
                  ville, superficie, nombre_pieces, nombre_chambres, etage, nombre_salles_bain, opportunite,
                  prestige, prix_vente, loyer_mensuel, statut, date_mise_en_ligne, proprietaire_id)
SELECT * FROM (
    SELECT NOW(6) AS date_creation, NOW(6) AS date_modification, 0 AS version, reference, type_bien, type_offre, titre,
           description, ville, superficie, pieces, chambres, etage, sdb, opportunite, prestige, prix, loyer,
           'DISPONIBLE' AS statut, CURDATE() - INTERVAL jours DAY AS mise_en_ligne, @proprietaire AS proprietaire_id
    FROM demo_bien
) AS n
ON DUPLICATE KEY UPDATE titre = n.titre, description = n.description, ville = n.ville, superficie = n.superficie,
    nombre_pieces = n.pieces, nombre_chambres = n.chambres, etage = n.etage, nombre_salles_bain = n.sdb,
    opportunite = n.opportunite, prestige = n.prestige, prix_vente = n.prix, loyer_mensuel = n.loyer,
    version = bien.version + 1, date_modification = NOW(6);

INSERT INTO bien_photo (bien_id, ordre, url)
SELECT b.id, 0, CONCAT('/api/photos/', d.photo) FROM demo_bien d JOIN bien b ON b.reference = d.reference;

-- Photos supplémentaires (intérieurs) pour montrer la galerie de la fiche d'un bien
INSERT INTO bien_photo (bien_id, ordre, url)
SELECT b.id, x.ordre, CONCAT('/api/photos/00000000-0000-4000-8000-0000000000', x.numero, '.jpg')
FROM bien b JOIN (
    SELECT 'DEMO-2026-0001' AS reference, 1 AS ordre, '15' AS numero UNION ALL SELECT 'DEMO-2026-0001', 2, '17'
    UNION ALL SELECT 'DEMO-2026-0001', 3, '02'
    UNION ALL SELECT 'DEMO-2026-0004', 1, '08' UNION ALL SELECT 'DEMO-2026-0004', 2, '16'
    UNION ALL SELECT 'DEMO-2026-0004', 3, '17' UNION ALL SELECT 'DEMO-2026-0004', 4, '03'
    UNION ALL SELECT 'DEMO-2026-0007', 1, '18' UNION ALL SELECT 'DEMO-2026-0007', 2, '15'
    UNION ALL SELECT 'DEMO-2026-0008', 1, '16' UNION ALL SELECT 'DEMO-2026-0008', 2, '18'
) x ON x.reference = b.reference;

INSERT INTO bien_equipement (bien_id, equipement)
SELECT b.id, e.equipement
FROM bien b JOIN (
    SELECT 'DEMO-2026-0001' AS reference, 'PARKING' AS equipement UNION ALL SELECT 'DEMO-2026-0001', 'ASCENSEUR'
    UNION ALL SELECT 'DEMO-2026-0001', 'BALCON'
    UNION ALL SELECT 'DEMO-2026-0002', 'PARKING' UNION ALL SELECT 'DEMO-2026-0002', 'CHAUFFAGE_CENTRAL'
    UNION ALL SELECT 'DEMO-2026-0002', 'BALCON'
    UNION ALL SELECT 'DEMO-2026-0003', 'ASCENSEUR' UNION ALL SELECT 'DEMO-2026-0003', 'TERRASSE'
    UNION ALL SELECT 'DEMO-2026-0004', 'TERRASSE' UNION ALL SELECT 'DEMO-2026-0004', 'PARKING'
    UNION ALL SELECT 'DEMO-2026-0004', 'ASCENSEUR' UNION ALL SELECT 'DEMO-2026-0004', 'CLIMATISATION'
    UNION ALL SELECT 'DEMO-2026-0005', 'JARDIN' UNION ALL SELECT 'DEMO-2026-0005', 'PISCINE'
    UNION ALL SELECT 'DEMO-2026-0005', 'GARAGE' UNION ALL SELECT 'DEMO-2026-0005', 'GARDIENNAGE'
    UNION ALL SELECT 'DEMO-2026-0006', 'PISCINE' UNION ALL SELECT 'DEMO-2026-0006', 'JARDIN'
    UNION ALL SELECT 'DEMO-2026-0006', 'GARAGE' UNION ALL SELECT 'DEMO-2026-0006', 'GARDIENNAGE'
    UNION ALL SELECT 'DEMO-2026-0007', 'MEUBLE' UNION ALL SELECT 'DEMO-2026-0007', 'CLIMATISATION'
    UNION ALL SELECT 'DEMO-2026-0007', 'CUISINE_EQUIPEE'
    UNION ALL SELECT 'DEMO-2026-0008', 'BALCON' UNION ALL SELECT 'DEMO-2026-0008', 'PARKING'
    UNION ALL SELECT 'DEMO-2026-0008', 'VUE_MER'
    UNION ALL SELECT 'DEMO-2026-0009', 'CLIMATISATION'
    UNION ALL SELECT 'DEMO-2026-0011', 'PARKING' UNION ALL SELECT 'DEMO-2026-0011', 'CLIMATISATION'
) e ON e.reference = b.reference;

DROP TEMPORARY TABLE demo_bien;
