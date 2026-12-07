import { Link, NavLink, Outlet } from 'react-router'
import BoutonDeconnexion from '../../components/BoutonDeconnexion'
import { accueil, useAuth } from '../../contexts/AuthContext'

function ClientLayout() {
  const { utilisateur } = useAuth()
  return (
    <div className="site">
      <header className="site-menu">
        <Link className="marque" to="/">AgenceImmo</Link>
        <nav aria-label="Menu principal">
          <NavLink to="/biens">Nos biens</NavLink>
          {utilisateur && (
            <NavLink to={accueil(utilisateur.role)}>
              {utilisateur.role === 'CLIENT' ? 'Mon espace' : 'Espace professionnel'}
            </NavLink>
          )}
          {utilisateur === null && <NavLink to="/connexion">Connexion</NavLink>}
          {utilisateur === null && <NavLink to="/inscription">Créer un compte</NavLink>}
          {utilisateur && <BoutonDeconnexion />}
        </nav>
      </header>
      <main><Outlet /></main>
      <footer>
        <span>AgenceImmo</span>
        <Link to="/espace-pro/connexion">Accès professionnel</Link>
      </footer>
    </div>
  )
}

export default ClientLayout
