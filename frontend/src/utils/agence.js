// Identité de l'agence affichée sur le site public : à modifier ici seulement.
// Les coordonnées ci-dessous sont des valeurs d'exemple, à remplacer par les vraies.
export const AGENCE = {
  nom: 'SweetSpace',
  slogan: 'Votre espace, notre passion',
  presentation:
    "SweetSpace, agence immobilière tunisienne, vous accompagne pour acheter, vendre ou louer appartements, villas, " +
    'duplex, terrains, bureaux et locaux commerciaux, de la première visite jusqu’à la signature du contrat.',
  adresse: 'Avenue Habib Bourguiba, 1000 Tunis, Tunisie',
  telephones: ['+216 70 000 000', '+216 71 000 000'],
  // Numéro WhatsApp ; laisser vide pour masquer le bouton
  whatsapp: '+216 70 000 000',
  email: 'contact@sweetspace.tn',
  horaires: 'Du lundi au vendredi de 8 h 30 à 18 h, le samedi de 9 h à 13 h',
  // Réseaux sociaux : une icône n'est affichée que si son adresse est renseignée
  reseaux: { facebook: '', instagram: '', linkedin: '' },
  regions: ['Tunis', 'Hammamet', 'Sfax', 'Sousse', 'Monastir', 'Djerba', 'Bizerte', 'Tabarka'],
}

// Section « Journée de l'Immobilier » : dates et lieu d'exemple, à remplacer
export const JOURNEE = {
  dates: '2, 3 et 4 octobre',
  lieu: 'Paris (adresse communiquée à la réservation)',
  conseil: 'Achat, vente, location ou estimation de votre bien en Tunisie.',
}

export const lienTelephone = (numero) => `tel:${numero.replace(/\s/g, '')}`

export const lienWhatsapp = (message) =>
  `https://wa.me/${AGENCE.whatsapp.replace(/\D/g, '')}?text=${encodeURIComponent(message)}`

export const lienEmail = (objet) => `mailto:${AGENCE.email}${objet ? `?subject=${encodeURIComponent(objet)}` : ''}`
