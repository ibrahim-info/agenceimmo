import { Link, useLocation } from 'react-router'
import Alerte from '../../components/Alerte'
import { useAuth } from '../../contexts/AuthContext'

function MonEspace() {
  const { utilisateur } = useAuth()
  return (
    <>
      <h1>Bonjour {utilisateur.prenom}</h1>
      <Alerte>{useLocation().state?.refus}</Alerte>
      <div className="actions">
        <Link className="bouton" to="/mon-espace/visites">Mes demandes de visite</Link>
        <Link className="bouton" to="/mon-espace/contrats">Mes contrats</Link>
        <Link className="bouton" to="/mon-espace/profil">Mon profil</Link>
      </div>
    </>
  )
}

export default MonEspace
