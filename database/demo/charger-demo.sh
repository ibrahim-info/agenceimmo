#!/usr/bin/env bash
# Charge les biens de démonstration de la page d'accueil SweetSpace, puis l'activité de l'agence
# (comptes agent, directeur, administrateur et clients ; propriétaires ; visites ; contrats ; paiements).
# À lancer depuis la racine du projet, base démarrée et backend démarré au moins une fois
# (Hibernate doit avoir créé les colonnes et la table des équipements).
set -e
cd "$(dirname "$0")/../.."

DOSSIER_PHOTOS="${APP_PHOTOS_DOSSIER:-uploads/photos}"   # app.photos.dossier
mkdir -p "$DOSSIER_PHOTOS"
cp database/demo/photos/00000000-0000-4000-8000-0000000000*.jpg "$DOSSIER_PHOTOS"/
echo "Photos copiées dans $DOSSIER_PHOTOS."

docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
    < database/demo/biens-demo.sql
echo "Biens de démonstration chargés (références DEMO-2026-0001 à DEMO-2026-0014)."

docker exec -i agenceimmo-db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere' \
    < database/demo/activite-demo.sql
echo "Activité de démonstration chargée. Comptes (mot de passe demo2026) :"
echo "  espace pro    : agent@sweetspace.test, directeur@sweetspace.test, admin@sweetspace.test"
echo "  espace client : amira@client.test, youssef@client.test, mariem@client.test, karim@client.test, salma@client.test"
