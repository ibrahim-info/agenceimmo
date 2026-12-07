function BadgeActif({ actif }) {
  return <span className={`badge ${actif ? 'badge-disponible' : 'badge-retire'}`}>{actif ? 'Actif' : 'Inactif'}</span>
}

export default BadgeActif
