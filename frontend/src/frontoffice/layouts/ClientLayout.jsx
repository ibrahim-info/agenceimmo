import { useEffect, useState } from 'react'
import { Link, Outlet, useLocation } from 'react-router'
import BoutonDeconnexion from '../../components/BoutonDeconnexion'
import Icone from '../../components/Icone'
import { accueil, useAuth } from '../../contexts/AuthContext'
import { AGENCE, lienEmail, lienTelephone } from '../../utils/agence'
import Logo from '../components/Logo'
import '../vitrine.css'

// Menu principal, dans l'ordre du site de référence
export const MENU = [
  { label: 'Accueil', href: '/' },
  { label: 'Présentation', href: '/presentation' },
  { label: 'Location', href: '/biens?offre=LOCATION' },
  { label: 'Vente', href: '/biens?offre=VENTE' },
  { label: 'Terrains', href: '/biens?type=TERRAIN' },
  { label: 'Contact', href: '/contact' },
]

// Pages en pleine largeur, sous un en-tête qui peut être transparent
const PAGES_VITRINE = ['/', '/presentation', '/contact']

function ClientLayout() {
  const { pathname, search, hash } = useLocation()
  const [defile, setDefile] = useState(false)
  const [menuOuvert, setMenuOuvert] = useState(false)
  const vitrine = PAGES_VITRINE.includes(pathname)
  // Sur la bannière de l'accueil, l'en-tête est transparent tant que la page n'a pas défilé
  const transparent = pathname === '/' && !defile && !menuOuvert

  useEffect(() => {
    const surDefilement = () => setDefile(window.scrollY > 40)
    surDefilement()
    window.addEventListener('scroll', surDefilement, { passive: true })
    return () => window.removeEventListener('scroll', surDefilement)
  }, [])

  // Nouvelle page : menu mobile refermé, retour en haut (ou vers l'ancre demandée)
  useEffect(() => {
    setMenuOuvert(false)
    if (hash) document.getElementById(hash.slice(1))?.scrollIntoView()
    else window.scrollTo(0, 0)
  }, [pathname, search, hash])

  const actif = (href) => href === pathname + search

  return (
    <div className="site vitrine-site">
      <header className={`ss-entete${transparent ? ' ss-entete-transparent' : ''}${defile ? ' ss-entete-reduit' : ''}`}>
        <div className="ss-entete-barre">
          <Link to="/" className="ss-entete-logo" aria-label={`${AGENCE.nom}, accueil`}><Logo clair={transparent} /></Link>
          <nav className="ss-menu" aria-label="Menu principal">
            {MENU.map((lien) => (
              <Link key={lien.href} to={lien.href} aria-current={actif(lien.href) ? 'page' : undefined}>{lien.label}</Link>
            ))}
          </nav>
          <div className="ss-entete-actions">
            <div className="ss-telephones">
              {AGENCE.telephones.map((numero) => (
                <a key={numero} href={lienTelephone(numero)}><Icone nom="telephone" taille={12} />{numero}</a>
              ))}
            </div>
            <Compte />
            <button type="button" className="ss-burger" aria-label="Menu" aria-expanded={menuOuvert}
              onClick={() => setMenuOuvert(!menuOuvert)}>
              <Icone nom={menuOuvert ? 'fermer' : 'menu'} taille={22} />
            </button>
          </div>
        </div>
        {menuOuvert && (
          <div className="ss-menu-mobile">
            <nav aria-label="Menu principal">
              {MENU.map((lien) => <Link key={lien.href} to={lien.href}>{lien.label}</Link>)}
            </nav>
            <div className="ss-menu-mobile-contact">
              {AGENCE.telephones.map((numero) => (
                <a key={numero} href={lienTelephone(numero)}><span><Icone nom="telephone" taille={14} /></span>{numero}</a>
              ))}
              <Compte mobile />
            </div>
          </div>
        )}
      </header>

      <main className={vitrine ? 'vitrine' : 'ss-contenu'}><Outlet /></main>

      <PiedDePage />
    </div>
  )
}

// Accès au compte : connexion, espace client ou professionnel
function Compte({ mobile = false }) {
  const { utilisateur } = useAuth()
  if (utilisateur === undefined) return null
  if (utilisateur === null) {
    return (
      <div className={mobile ? 'ss-compte ss-compte-mobile' : 'ss-compte'}>
        <Link to="/connexion" className="ss-bouton-compte"><Icone nom="personne" taille={14} />Connexion</Link>
        {mobile && <Link to="/inscription">Créer un compte</Link>}
      </div>
    )
  }
  return (
    <div className={mobile ? 'ss-compte ss-compte-mobile' : 'ss-compte'}>
      <Link to={accueil(utilisateur.role)} className="ss-bouton-compte">
        <Icone nom="personne" taille={14} />{utilisateur.role === 'CLIENT' ? 'Mon espace' : 'Espace pro'}
      </Link>
      <BoutonDeconnexion className="ss-bouton-compte ss-bouton-deconnexion">Se déconnecter</BoutonDeconnexion>
    </div>
  )
}

function PiedDePage() {
  const reseaux = Object.entries(AGENCE.reseaux).filter(([, url]) => url)
  return (
    <footer className="ss-pied" id="contact">
      <div className="ss-conteneur">
        <div className="ss-pied-colonnes">
          <div className="ss-pied-identite">
            <Logo clair />
            <p>{AGENCE.presentation}</p>
            {reseaux.length > 0 && (
              <div className="ss-reseaux">
                {reseaux.map(([reseau, url]) => (
                  <a key={reseau} href={url} target="_blank" rel="noopener noreferrer" aria-label={reseau}><Icone nom={reseau} taille={18} /></a>
                ))}
              </div>
            )}
          </div>
          <div>
            <h2>Navigation</h2>
            <ul>{MENU.map((lien) => <li key={lien.href}><Link to={lien.href}>{lien.label}</Link></li>)}</ul>
          </div>
          <div>
            <h2>Principales Régions</h2>
            <ul>
              {AGENCE.regions.map((ville) => (
                <li key={ville}><Link to={`/biens?ville=${encodeURIComponent(ville)}`}>{ville}</Link></li>
              ))}
            </ul>
          </div>
          <div>
            <h2>Nous Contacter</h2>
            <ul className="ss-pied-contact">
              <li><Icone nom="lieu" />{AGENCE.adresse}</li>
              {AGENCE.telephones.map((numero) => (
                <li key={numero}><Icone nom="telephone" /><a href={lienTelephone(numero)}>{numero}</a></li>
              ))}
              <li><Icone nom="email" /><a href={lienEmail()}>{AGENCE.email}</a></li>
              <li><Icone nom="horloge" />{AGENCE.horaires}</li>
            </ul>
          </div>
        </div>
        <div className="ss-pied-bas">
          <p>© {new Date().getFullYear()} {AGENCE.nom}. Tous droits réservés.</p>
          <nav aria-label="Informations légales">
            <Link to="/presentation#mentions-legales">Mentions légales</Link>
            <Link to="/espace-pro/connexion">Accès professionnel</Link>
          </nav>
        </div>
      </div>
    </footer>
  )
}

export default ClientLayout
