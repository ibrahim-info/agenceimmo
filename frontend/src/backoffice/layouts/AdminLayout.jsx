import { NavLink, Outlet } from 'react-router'
import BoutonDeconnexion from '../../components/BoutonDeconnexion'
import { useAuth } from '../../contexts/AuthContext'

function AdminLayout() {
  const { utilisateur } = useAuth()
  return (
    <div className="pro">
      <header className="pro-menu">
        <strong>AgenceImmo</strong>
        <nav aria-label="Menu professionnel">
          <NavLink to="/espace-pro/dashboard">Tableau de bord</NavLink>
          <NavLink to="/espace-pro/biens">Biens</NavLink>
          <NavLink to="/espace-pro/proprietaires">Propriétaires</NavLink>
          {utilisateur.role === 'ADMIN' && <NavLink to="/espace-pro/clients">Clients</NavLink>}
          <NavLink to="/espace-pro/visites">Visites</NavLink>
          <NavLink to="/espace-pro/contrats">Contrats</NavLink>
          <NavLink to="/espace-pro/paiements">Paiements</NavLink>
          {utilisateur.role === 'ADMIN' && <NavLink to="/espace-pro/utilisateurs">Utilisateurs</NavLink>}
        </nav>
        <div className="pro-compte">
          <span>{utilisateur.prenom} {utilisateur.nom}</span>
          <BoutonDeconnexion />
        </div>
      </header>
      <main><Outlet /></main>
    </div>
  )
}

export default AdminLayout
