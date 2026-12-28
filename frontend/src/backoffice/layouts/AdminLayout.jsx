import { Link, NavLink, Outlet } from 'react-router'
import BoutonDeconnexion from '../../components/BoutonDeconnexion'
import Icone from '../../components/Icone'
import { useAuth } from '../../contexts/AuthContext'
import Logo from '../../frontoffice/components/Logo'
// Jetons (couleurs, polices) et logo SweetSpace, communs avec le site public
import '../../frontoffice/vitrine.css'
import '../pro.css'

const MENU = [
  { lien: '/espace-pro/dashboard', libelle: 'Tableau de bord', icone: 'grille' },
  { lien: '/espace-pro/biens', libelle: 'Biens', icone: 'maison' },
  { lien: '/espace-pro/proprietaires', libelle: 'Propriétaires', icone: 'cle' },
  { lien: '/espace-pro/clients', libelle: 'Clients', icone: 'personne' },
  { lien: '/espace-pro/visites', libelle: 'Visites', icone: 'calendrier' },
  { lien: '/espace-pro/contrats', libelle: 'Contrats', icone: 'document' },
  { lien: '/espace-pro/paiements', libelle: 'Paiements', icone: 'paiement' },
  { lien: '/espace-pro/actualites', libelle: 'Actualités', icone: 'annonce' },
  { lien: '/espace-pro/utilisateurs', libelle: 'Utilisateurs', icone: 'groupe', direction: true },
]

const ROLES = { AGENT: 'Agent', ADMIN: 'Administrateur', DIRECTEUR: 'Directeur · lecture seule' }

function AdminLayout() {
  const { utilisateur } = useAuth()
  const initiales = `${utilisateur.prenom?.[0] ?? ''}${utilisateur.nom?.[0] ?? ''}`.toUpperCase()

  return (
    <div className="pro">
      <header className="pro-barre">
        <Link to="/espace-pro/dashboard" className="pro-logo" aria-label="SweetSpace, tableau de bord">
          <Logo clair />
        </Link>
        <nav aria-label="Menu professionnel" className="pro-navigation">
          {MENU.filter((entree) => !entree.direction || utilisateur.role !== 'AGENT').map(({ lien, libelle, icone }) => (
            <NavLink key={lien} to={lien}>
              <Icone nom={icone} taille={18} />
              <span>{libelle}</span>
            </NavLink>
          ))}
        </nav>
        <div className="pro-compte">
          <div className="pro-identite">
            <span className="pro-avatar" aria-hidden="true">{initiales}</span>
            <span>
              <strong>{utilisateur.prenom} {utilisateur.nom}</strong>
              <small>{ROLES[utilisateur.role] ?? utilisateur.role}</small>
            </span>
          </div>
          <NavLink to="/espace-pro/profil">
            <Icone nom="personne" taille={18} />
            <span>Mon profil</span>
          </NavLink>
          <BoutonDeconnexion className="pro-deconnexion">
            <Icone nom="sortie" taille={18} />
            <span>Déconnexion</span>
          </BoutonDeconnexion>
        </div>
      </header>
      <main><Outlet /></main>
    </div>
  )
}

export default AdminLayout
