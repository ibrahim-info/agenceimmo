export const TYPES_BIEN = {
  APPARTEMENT: 'Appartement',
  VILLA: 'Villa',
  MAISON: 'Maison',
  TERRAIN: 'Terrain',
  LOCAL_COMMERCIAL: 'Local commercial',
  BUREAU: 'Bureau',
}

export const TYPES_OFFRE = { VENTE: 'Vente', LOCATION: 'Location' }

export const STATUTS = {
  DISPONIBLE: 'Disponible',
  RESERVE: 'Réservé',
  VENDU: 'Vendu',
  LOUE: 'Loué',
  RETIRE: 'Retiré',
}

const formatMontant = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 3 })
const formatNombre = new Intl.NumberFormat('fr-FR')

export function prix(bien) {
  return bien.typeOffre === 'VENTE'
    ? `${formatMontant.format(bien.prixVente)} TND`
    : `${formatMontant.format(bien.loyerMensuel)} TND / mois`
}

export const surface = (valeur) => `${formatNombre.format(valeur)} m²`

// « 2026-12-04 » devient « 04/12/2026 »
export const date = (iso) => iso.split('-').reverse().join('/')
