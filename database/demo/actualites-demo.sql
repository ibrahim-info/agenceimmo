-- =====================================================================
-- Cinq publications fictives pour la page d'accueil : trois événements et deux actualités.
-- Les dates sont calculées à partir du jour du chargement.
-- Lancé à la main par database/demo/charger-demo.sh (jamais automatiquement).
-- Relançable : une publication dont le titre existe déjà n'est ni recréée ni modifiée.
-- =====================================================================

SET NAMES utf8mb4;

INSERT INTO actualite (date_creation, date_modification, type, titre, texte, date_debut, date_fin, lieu,
                       infos_pratiques, publiee)
SELECT NOW(6), NOW(6), d.type, d.titre, d.texte, d.date_debut, d.date_fin, d.lieu, d.infos, b'1'
FROM (
    SELECT 1 AS ordre, 'EVENEMENT' AS type, 'Journée portes ouvertes à l''agence' AS titre,
           'Venez rencontrer nos conseillers, découvrir nos biens disponibles et poser toutes vos questions sur l''achat, la vente ou la location.' AS texte,
           CURDATE() + INTERVAL 14 DAY AS date_debut, NULL AS date_fin,
           'Agence SweetSpace' AS lieu, 'De 9 h à 17 h, entrée libre.' AS infos
    UNION ALL SELECT 2, 'EVENEMENT', 'Atelier : réussir son premier achat',
           'Budget, crédit bancaire, visites, signature : nos experts vous expliquent chaque étape d''un premier achat immobilier.',
           CURDATE() + INTERVAL 28 DAY, NULL, 'Agence SweetSpace', 'Durée : 2 heures. Gratuit, places limitées.'
    UNION ALL SELECT 3, 'EVENEMENT', 'Rencontrons-nous à Paris',
           'L''équipe SweetSpace vous accueille en face à face pour échanger avec un expert sur votre projet immobilier en Tunisie.',
           CURDATE() + INTERVAL 45 DAY, CURDATE() + INTERVAL 47 DAY, 'Paris (adresse communiquée à la réservation)',
           'Rendez-vous de 30 minutes, gratuit et sans engagement.'
    UNION ALL SELECT 4, 'ACTUALITE', 'Suivez vos visites et vos paiements en ligne',
           'Votre espace client réunit vos demandes de visite, vos contrats, vos paiements et vos reçus. Créez votre compte en quelques minutes.',
           NULL, NULL, NULL, NULL
    UNION ALL SELECT 5, 'ACTUALITE', 'De nouveaux biens en ligne',
           'Appartements, villas, bureaux et terrains : de nouvelles annonces ont rejoint notre catalogue. Demandez une visite directement depuis la fiche du bien.',
           NULL, NULL, NULL, NULL
) d
WHERE NOT EXISTS (SELECT 1 FROM actualite a WHERE a.titre = d.titre)
ORDER BY d.ordre;
