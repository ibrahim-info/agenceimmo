import { NavLink, Outlet, useLocation, useMatch } from 'react-router'
import Alerte from '../../components/Alerte'
import BoutonDeconnexion from '../../components/BoutonDeconnexion'
import Icone from '../../components/Icone'
import { useAuth } from '../../contexts/AuthContext'

const RUBRIQUES = [
  { chemin: '/mon-espace/visites', libelle: 'Mes visites', icone: 'calendrier' },
  { chemin: '/mon-espace/contrats', libelle: 'Mes contrats', icone: 'cle' },
  { chemin: '/mon-espace/paiements', libelle: 'Mes paiements', icone: 'coche' },
  { chemin: '/mon-espace/profil', libelle: 'Mon profil', icone: 'personne' },
]

// Espace client : les rubriques restent affichées en haut, la rubrique choisie s'affiche juste en dessous
function MonEspace() {
  const { utilisateur } = useAuth()
  const accueilEspace = useMatch('/mon-espace')
  return (
    <div className="ss-espace">
      <div className="ss-espace-entete">
        <p className="ss-espace-bonjour">Bonjour {utilisateur.prenom}</p>
        <BoutonDeconnexion className="ss-bouton ss-bouton-clair" />
      </div>
      <Alerte>{useLocation().state?.refus}</Alerte>
      <nav className="ss-espace-onglets" aria-label="Mon espace">
        {RUBRIQUES.map((r) => (
          <NavLink key={r.chemin} to={r.chemin}><Icone nom={r.icone} />{r.libelle}</NavLink>
        ))}
      </nav>
      <div className="ss-espace-contenu">
        {accueilEspace ? <p className="vide">Choisissez une rubrique ci-dessus.</p> : <Outlet />}
      </div>
    </div>
  )
}

export default MonEspace
