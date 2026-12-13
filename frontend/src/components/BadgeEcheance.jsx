import { STATUTS_PAIEMENT } from '../utils/format'

// Une échéance dépassée et non soldée est affichée « En retard », même avant le passage de la tâche nocturne ;
// si une partie est déjà réglée, on le précise.
function BadgeEcheance({ echeance }) {
  const statut = echeance.enRetard ? 'EN_RETARD' : echeance.statut
  const partiel = statut === 'EN_RETARD' && echeance.montantPaye > 0
  return (
    <span className={`badge badge-${statut.toLowerCase()}`}>
      {STATUTS_PAIEMENT[statut]}{partiel && ' (partiel)'}
    </span>
  )
}

export default BadgeEcheance
