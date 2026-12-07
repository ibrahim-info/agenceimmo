import { STATUTS } from '../utils/format'

function BadgeStatut({ statut }) {
  return <span className={`badge badge-${statut.toLowerCase()}`}>{STATUTS[statut]}</span>
}

export default BadgeStatut
