#!/usr/bin/env bash
# Recharge les données de démonstration (biens, comptes, visites, contrats, paiements, publications)
# et télécharge les photos manquantes. Base et backend démarrés.
# Au premier démarrage, demarrer.sh le fait déjà si la base ne contient aucun bien.
set -e
cd "$(dirname "$0")/../.."
node scripts/preparer.mjs images || true   # une photo manquante n'empêche pas de charger les données
node scripts/preparer.mjs donnees --forcer
