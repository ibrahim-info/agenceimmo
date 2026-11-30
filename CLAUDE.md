# AgenceImmo

## Description
Application web de gestion d'une agence immobilière.
Projet universitaire JEE utilisant Spring Boot, Java et React.

## Technologies
- Java 21
- Spring Boot
- Maven
- Spring Data JPA
- Hibernate
- MySQL
- React
- TypeScript

## Architecture
Le backend est organisé selon une architecture orientée services.
Le projet n'utilise pas de microservices.

Organisation générale :
- entity : entités JPA
- repository : accès aux données
- service : logique métier
- controller : API REST

## Fonctionnalités
- Gestion des utilisateurs
- Gestion des clients
- Gestion des agents
- Gestion des biens immobiliers
- Gestion des propriétaires
- Gestion des visites
- Gestion des contrats
- Gestion des paiements
- Recherche de biens
- Dashboard administrateur et agent

## Règles de développement
- Ne pas complexifier inutilement l'architecture.
- Ne pas créer de microservices.
- Respecter la structure existante.
- Ne pas modifier plusieurs fonctionnalités sans nécessité.
- Privilégier un code simple et compréhensible.
- Expliquer les modifications apportées.
- Ne pas supprimer du code existant sans justification.
- Vérifier la compilation après les modifications.
- Utiliser Java 21.
- Respecter les conventions Java et Spring Boot.

## Méthode de travail
Avant toute modification :
1. Analyser les fichiers concernés.
2. Comprendre l'architecture existante.
3. Proposer une solution adaptée.
4. Modifier uniquement les fichiers nécessaires.
5. Expliquer les modifications.
6. Tester la fonctionnalité.

## État actuel
Le projet Spring Boot est initialisé.
La configuration Maven est en place.
La connexion et la configuration de la base de données
sont en cours de développement.

