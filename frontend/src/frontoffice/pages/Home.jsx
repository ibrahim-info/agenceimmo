import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import Icone from '../../components/Icone'
import { catalogueService } from '../../services/catalogueService'
import { parametres } from '../../services/api'
import { actualiteService } from '../../services/actualiteService'
import { AGENCE } from '../../utils/agence'
import { periode, TYPES_ACTUALITE, TYPES_BIEN } from '../../utils/format'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { CarteBien } from '../components/CartesBiens'

const PHOTOS_BANNIERE = ['/images/accueil/hero-1.jpg', '/images/accueil/hero-2.jpg', '/images/accueil/hero-3.jpg', '/images/accueil/hero-4.jpg']

// Sections de biens, dans l'ordre du site de référence : filtre du catalogue et lien « Voir plus »
const SECTIONS = [
  { titre: 'Meilleures Opportunités', filtre: { opportunite: true } },
  { titre: 'Biens de prestige', filtre: { prestige: true } },
  { titre: 'Location', filtre: { offre: 'LOCATION' } },
  { titre: 'Bureaux et commerces', filtre: { professionnel: true } },
  { titre: 'Terrains', filtre: { type: 'TERRAIN' } },
]

function Home() {
  return (
    <>
      <Banniere />

      <section className="ss-section ss-intro" id="presentation">
        <div className="ss-conteneur">
          <h2 className="ss-titre-principal">Trouver la perle rare</h2>
          <div className="ss-trait" />
          <p className="ss-chapeau">
            Sélection exclusive des propriétés les plus prestigieuses actuellement disponibles sur le marché tunisien.
          </p>
        </div>
      </section>

      {SECTIONS.map((section, i) => <SectionBiens key={section.titre} {...section} grise={i % 2 === 0} />)}

      <section className="ss-cta">
        <div className="ss-cta-reflet" aria-hidden="true" />
        <div className="ss-conteneur ss-cta-contenu">
          <div className="ss-cta-texte">
            <h2>Vous souhaitez vendre ou louer votre propriété ?</h2>
            <p>
              Confiez-la à {AGENCE.nom} et bénéficiez d'une visibilité auprès d'acheteurs et locataires sérieux.<br />
              Nos experts vous guident à chaque étape, de l'estimation jusqu'à la signature du contrat.
            </p>
            <div className="ss-boutons">
              <Link to="/contact" className="ss-bouton ss-bouton-accent">Nous Contacter</Link>
              <a href="#rendez-vous" className="ss-bouton ss-bouton-contour" onClick={(e) => {
                e.preventDefault()
                document.getElementById('rendez-vous')?.scrollIntoView({ behavior: 'smooth' })
              }}>
                <Icone nom="calendrier" taille={20} /> Réserver un rendez-vous
              </a>
            </div>
          </div>
          <div className="ss-cta-medaillon" aria-hidden="true">
            <div className="ss-cta-cercle"><Icone nom="cle" taille={72} /></div>
            <span>Vente &amp; Location</span>
          </div>
        </div>
      </section>

      <Actualites />
    </>
  )
}

// Bannière : photos qui défilent toutes les 5 secondes, titre et recherche rapide
function Banniere() {
  const naviguer = useNavigate()
  const [photo, setPhoto] = useState(0)
  const { donnees: villes } = useChargement(catalogueService.villes, [])

  useEffect(() => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return undefined
    const minuterie = setInterval(() => setPhoto((p) => (p + 1) % PHOTOS_BANNIERE.length), 5000)
    return () => clearInterval(minuterie)
  }, [])

  function rechercher(e) {
    e.preventDefault()
    naviguer(`/biens${parametres(lireFormulaire(e.target))}`)
  }

  return (
    <section className="ss-banniere">
      <div className="ss-banniere-photos" style={{ transform: `translateX(-${photo * 100}%)` }}>
        {PHOTOS_BANNIERE.map((src, i) => (
          <img key={src} src={src} alt="" width="1920" height="1280" loading={i === 0 ? 'eager' : 'lazy'}
            fetchPriority={i === 0 ? 'high' : 'low'} />
        ))}
      </div>
      <div className="ss-banniere-voile" />
      <div className="ss-conteneur ss-banniere-contenu">
        <h1>Découvrez votre <span>Propriété Idéale</span> en Tunisie</h1>
        <p>Trouvez votre maison de rêve dès aujourd'hui.</p>
        <form className="ss-recherche" role="search" onSubmit={rechercher}>
          <div className="ss-recherche-ligne">
            <select name="offre" aria-label="Type de transaction" defaultValue="">
              <option value="">Achat ou Location</option>
              <option value="VENTE">Achat</option>
              <option value="LOCATION">Location</option>
            </select>
            <select name="type" aria-label="Type du bien" defaultValue="">
              <option value="">Types de biens</option>
              {Object.entries(TYPES_BIEN).map(([code, libelle]) => <option key={code} value={code}>{libelle}</option>)}
            </select>
            <select name="ville" aria-label="Zone" defaultValue="">
              <option value="">Zone, ville…</option>
              {(villes ?? []).map((ville) => <option key={ville} value={ville}>{ville}</option>)}
            </select>
          </div>
          <div className="ss-recherche-ligne">
            <select name="pieces" aria-label="Nombre de pièces" defaultValue="">
              <option value="">Nombre de pièces</option>
              {[1, 2, 3, 4, 5, 6].map((n) => <option key={n} value={n}>{n} pièce{n > 1 ? 's' : ''}</option>)}
            </select>
            <input name="reference" placeholder="Référence…" aria-label="Référence du bien" />
            <button className="ss-bouton ss-bouton-accent"><Icone nom="recherche" taille={20} /> Rechercher</button>
          </div>
        </form>
      </div>
    </section>
  )
}

// Trois biens d'une catégorie, et le lien vers la liste complète
function SectionBiens({ titre, filtre, grise }) {
  const { donnees, erreur } = useChargement(() => catalogueService.rechercher({ ...filtre, size: 3 }), [])
  const [ref, visible] = useApparition()

  return (
    <section className={grise ? 'ss-section ss-section-biens ss-fond-gris' : 'ss-section ss-section-biens'} ref={ref}>
      <div className="ss-conteneur">
        <div className="ss-section-entete">
          <div>
            <h2>{titre}</h2>
            <div className="ss-trait ss-trait-court" />
          </div>
          <Link to={`/biens${parametres(filtre)}`} className="ss-voir-plus">Voir plus <Icone nom="fleche" /></Link>
        </div>
        {erreur && <p className="ss-vide">Impossible de charger les biens pour le moment.</p>}
        {donnees?.content.length === 0 && <p className="ss-vide">Aucun bien dans cette catégorie pour le moment.</p>}
        <ul className="ss-grille ss-grille-accueil">
          {!donnees && !erreur && [0, 1, 2].map((i) => <li key={i} className="ss-carte-attente" aria-hidden="true" />)}
          {donnees?.content.map((bien, i) => (
            <li key={bien.id} className={visible ? 'ss-apparait' : 'ss-cache'} style={{ animationDelay: `${i * 0.1}s` }}>
              <CarteBien bien={bien} />
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}

// Actualités et événements publiés par le personnel depuis l'espace pro ; rien n'est affiché s'il n'y en a pas
function Actualites() {
  const { donnees } = useChargement(actualiteService.enLigne, [])
  if (!donnees?.length) return null
  return (
    <section className="ss-section ss-journee" id="rendez-vous">
      {donnees.map((actualite) => <Actualite key={actualite.id} actualite={actualite} />)}
    </section>
  )
}

function Actualite({ actualite }) {
  const [ref, visible] = useApparition()
  const evenement = actualite.type === 'EVENEMENT'
  const infos = [
    { icone: 'calendrier', titre: 'Date', texte: actualite.dateDebut && periode(actualite.dateDebut, actualite.dateFin) },
    { icone: 'lieu', titre: 'Lieu', texte: actualite.lieu },
    { icone: 'horloge', titre: 'Informations pratiques', texte: actualite.infosPratiques },
  ].filter((info) => info.texte)

  return (
    <article className={`ss-conteneur ss-journee-contenu ${visible ? 'ss-apparait' : 'ss-cache'}`} ref={ref}>
      <p className="ss-surtitre">{TYPES_ACTUALITE[actualite.type]} — {AGENCE.nom}</p>
      <h2 className="ss-titre-principal">{actualite.titre}</h2>
      <div className="ss-trait ss-trait-centre" />
      <p className="ss-chapeau ss-journee-texte">{actualite.texte}</p>
      {infos.length > 0 && (
        <ul className="ss-journee-infos">
          {infos.map((info) => (
            <li key={info.icone}>
              <span className="ss-pastille"><Icone nom={info.icone} taille={20} /></span>
              <strong>{info.titre}</strong>
              <span>{info.texte}</span>
            </li>
          ))}
        </ul>
      )}
      {/* Sans action pour le moment : la prise de rendez-vous se fera dans la plateforme */}
      {evenement && (
        <button type="button" className="ss-bouton ss-bouton-accent">
          <Icone nom="calendrier" taille={20} /> Réserver mon rendez-vous
        </button>
      )}
    </article>
  )
}

// Vrai quand l'élément entre à l'écran (une seule fois) : déclenche l'animation d'apparition
function useApparition() {
  const ref = useRef(null)
  const [visible, setVisible] = useState(false)
  useEffect(() => {
    const element = ref.current
    if (!element || !('IntersectionObserver' in window)) {
      setVisible(true)
      return undefined
    }
    const observateur = new IntersectionObserver(([entree]) => {
      if (entree.isIntersecting) {
        setVisible(true)
        observateur.disconnect()
      }
    }, { rootMargin: '0px 0px -10% 0px' })
    observateur.observe(element)
    return () => observateur.disconnect()
  }, [])
  return [ref, visible]
}

export default Home
