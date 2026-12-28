const COORDONNEES = /^-?\d+(\.\d+)?,-?\d+(\.\d+)?$/

// Emplacement d'un bien sur Google Maps : ses coordonnées, son quartier, ou à défaut sa ville
export function carteDuBien(bien) {
  const ville = [bien.codePostal, bien.ville].filter(Boolean).join(' ')
  const precis = COORDONNEES.test(bien.emplacement ?? '')
  const quartier = precis ? null : bien.emplacement
  const lieu = [quartier, ville].filter(Boolean).join(', ')
  const recherche = encodeURIComponent(precis ? bien.emplacement : `${lieu}, Tunisie`)
  return {
    lieu,
    plan: `https://maps.google.com/maps?q=${recherche}&z=${bien.emplacement ? 15 : 13}&output=embed`,
    lien: `https://www.google.com/maps/search/?api=1&query=${recherche}`,
  }
}
