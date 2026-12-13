import { STATUTS_VISITE } from '../utils/format'

function BadgeVisite({ statut }) {
  return <span className={`badge badge-${statut.toLowerCase()}`}>{STATUTS_VISITE[statut]}</span>
}

export default BadgeVisite
