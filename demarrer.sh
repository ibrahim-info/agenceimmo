#!/usr/bin/env bash
# Démarre AgenceImmo : base MySQL (Docker), backend Spring Boot et frontend Vite.
# Les ports de l'application sont d'abord libérés : une ancienne instance encore
# lancée est arrêtée, ce qui évite l'erreur « Adresse déjà utilisée ».
# Au premier lancement, télécharge aussi les images et charge les données de base (scripts/preparer.mjs).
# Ctrl+C arrête le frontend et le backend.
set -e
cd "$(dirname "$0")"

PORT_BACKEND=8081   # server.port dans application.properties
PORT_FRONTEND=5173  # origine autorisée par le CORS (CorsConfig)

# Arrête le processus qui écoute sur le port $1 (arrêt propre, puis forcé après 10 s)
liberer_port() {
    local pids
    pids=$(lsof -t -iTCP:"$1" -sTCP:LISTEN 2>/dev/null || true)
    [ -z "$pids" ] && return 0
    echo "Port $1 occupé (PID $(echo $pids)) : arrêt du processus..."
    kill $pids 2>/dev/null || true
    for _ in $(seq 1 10); do
        lsof -t -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1 || { echo "Port $1 libéré."; return 0; }
        sleep 1
    done
    kill -9 $pids 2>/dev/null || true
    echo "Port $1 libéré (arrêt forcé)."
}

liberer_port "$PORT_BACKEND"
liberer_port "$PORT_FRONTEND"

# Images absentes de git ; sans connexion Internet, l'application démarre quand même
node scripts/preparer.mjs images || true

echo "Démarrage de la base de données..."
docker compose up -d database

echo "Démarrage du backend (port $PORT_BACKEND)..."
./mvnw -q spring-boot:run &
BACKEND=$!
# Attend le backend en arrière-plan, puis remplit la base si elle ne contient aucun bien
node scripts/preparer.mjs donnees &
DONNEES=$!
trap 'echo "Arrêt du backend..."; kill $BACKEND $DONNEES 2>/dev/null || true' EXIT

echo "Démarrage du frontend (port $PORT_FRONTEND)..."
# --strictPort : échoue au lieu de prendre un autre port, que le CORS refuserait
cd frontend
npm run dev -- --port "$PORT_FRONTEND" --strictPort
