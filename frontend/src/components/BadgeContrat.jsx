import { STATUTS_CONTRAT } from '../utils/format'

function BadgeContrat({ statut }) {
  return <span className={`badge badge-${statut.toLowerCase()}`}>{STATUTS_CONTRAT[statut]}</span>
}

export default BadgeContrat
