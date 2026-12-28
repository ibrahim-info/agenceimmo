export const TYPES_BIEN = {
  APPARTEMENT: 'Appartement',
  VILLA: 'Villa',
  MAISON: 'Maison',
  TERRAIN: 'Terrain',
  LOCAL_COMMERCIAL: 'Local commercial',
  BUREAU: 'Bureau',
}

export const TYPES_OFFRE = { VENTE: 'Vente', LOCATION: 'Location' }

export const EQUIPEMENTS = {
  PARKING: 'Parking',
  GARAGE: 'Garage',
  JARDIN: 'Jardin',
  BALCON: 'Balcon',
  TERRASSE: 'Terrasse',
  PISCINE: 'Piscine',
  ASCENSEUR: 'Ascenseur',
  CLIMATISATION: 'Climatisation',
  CHAUFFAGE_CENTRAL: 'Chauffage central',
  MEUBLE: 'Meublé',
  CUISINE_EQUIPEE: 'Cuisine équipée',
  VUE_MER: 'Vue mer',
  GARDIENNAGE: 'Gardiennage',
}

// Liste lisible des équipements d'un bien, ou « - »
export const equipements = (liste) => (liste?.length ? liste.map((e) => EQUIPEMENTS[e]).join(', ') : '-')

export const STATUTS = {
  DISPONIBLE: 'Disponible',
  RESERVE: 'Réservé',
  VENDU: 'Vendu',
  LOUE: 'Loué',
  RETIRE: 'Retiré',
}

const formatMontant = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 3 })
const formatNombre = new Intl.NumberFormat('fr-FR')
const formatCourt = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 3 })

export function prix(bien) {
  return bien.typeOffre === 'VENTE'
    ? `${formatMontant.format(bien.prixVente)} TND`
    : `${formatMontant.format(bien.loyerMensuel)} TND / mois`
}

// Montant sans décimales inutiles : « 375 000 »
export const nombre = (valeur) => formatCourt.format(valeur)

// Prix d'un bien sans décimales inutiles : « 2 400 TND / mois »
export const prixCourt = (bien) =>
  bien.typeOffre === 'VENTE' ? `${nombre(bien.prixVente)} TND` : `${nombre(bien.loyerMensuel)} TND / mois`

export const surface = (valeur) => `${formatNombre.format(valeur)} m²`

// « 2026-12-04 » devient « 04/12/2026 »
export const date = (iso) => iso.split('-').reverse().join('/')

export const STATUTS_CONTRAT = {
  BROUILLON: 'Brouillon',
  ACTIF: 'Actif',
  TERMINE: 'Terminé',
  RESILIE: 'Résilié',
}

export const MODES_PAIEMENT_VENTE = {
  COMPTANT: 'Comptant',
  CREDIT_BANCAIRE: 'Crédit bancaire',
  ECHELONNE: 'Échelonné',
}

export const MODES_PAIEMENT_LOYER = { ESPECES: 'Espèces', VIREMENT: 'Virement', CHEQUE: 'Chèque' }

export const STATUTS_PAIEMENT = {
  EN_ATTENTE: 'En attente',
  PARTIEL: 'Partiel',
  PAYE: 'Payé',
  EN_RETARD: 'En retard',
}

export const montant = (valeur) => `${formatMontant.format(valeur)} TND`

// Montant principal d'un contrat : prix convenu ou loyer mensuel
export const montantContrat = (contrat) =>
  contrat.type === 'VENTE' ? montant(contrat.prixConvenu) : `${montant(contrat.loyerMensuel)} / mois`

// « décembre 2026 »
export const moisAnnee = (mois, annee) =>
  new Date(annee, mois - 1).toLocaleDateString('fr-FR', { month: 'long', year: 'numeric' })

// Date du jour au format des champs date (AAAA-MM-JJ), dans le fuseau du navigateur
export function aujourdhui() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export const STATUTS_VISITE = {
  DEMANDEE: 'Demandée',
  PLANIFIEE: 'Planifiée',
  EFFECTUEE: 'Effectuée',
  ANNULEE: 'Annulée',
  REFUSEE: 'Refusée',
}

// Durées proposées pour une visite (15 à 180 minutes, 45 par défaut)
export const DUREES_VISITE = { 15: '15 min', 30: '30 min', 45: '45 min', 60: '1 h', 90: '1 h 30', 120: '2 h', 180: '3 h' }

// « 2026-12-20T10:00:00 » devient « 20/12/2026 à 10:00 »
export const dateHeure = (iso) => `${date(iso.slice(0, 10))} à ${iso.slice(11, 16)}`

export const heure = (iso) => iso.slice(11, 16)

// Valeur d'un champ datetime-local (AAAA-MM-JJTHH:MM) ; sans argument : maintenant, dans le fuseau du navigateur
export function champDateHeure(iso) {
  if (iso) return iso.slice(0, 16)
  const d = new Date()
  return `${aujourdhui()}T${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

export const TYPES_PAIEMENT = { LOCATION: 'Loyer', VENTE: 'Vente' }

// Ce que règle un paiement : « Loyer de décembre 2026 » ou « Paiement du prix »
export const objetPaiement = (paiement) =>
  paiement.mois ? `Loyer de ${moisAnnee(paiement.mois, paiement.annee)}` : 'Paiement du prix de vente'

// Premier jour de l'année en cours (AAAA-01-01)
export const debutAnnee = () => `${new Date().getFullYear()}-01-01`

export const TYPES_ACTUALITE = { EVENEMENT: 'Événement', ACTUALITE: 'Actualité' }

// Dates d'un événement : « 2 octobre 2026 » ou « du 2 au 4 octobre 2026 »
export function periode(debut, fin) {
  const jour = (iso, options) => new Date(`${iso}T00:00`).toLocaleDateString('fr-FR', options)
  const complet = { day: 'numeric', month: 'long', year: 'numeric' }
  if (!fin || fin === debut) return jour(debut, complet)
  const options = debut.slice(0, 7) === fin.slice(0, 7) ? { day: 'numeric' }
    : debut.slice(0, 4) === fin.slice(0, 4) ? { day: 'numeric', month: 'long' } : complet
  return `du ${jour(debut, options)} au ${jour(fin, complet)}`
}
