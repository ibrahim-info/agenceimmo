import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'
import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import Icone from '../../components/Icone'
import { useAuth } from '../../contexts/AuthContext'
import { catalogueService } from '../../services/catalogueService'
import { utilisateurService } from '../../services/utilisateurService'
import { visiteService } from '../../services/visiteService'
import { AGENCE, lienTelephone, lienWhatsapp } from '../../utils/agence'
import { champDateHeure, date, EQUIPEMENTS, nombre, prixCourt, STATUTS, TYPES_BIEN, TYPES_OFFRE } from '../../utils/format'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { CarteBien } from '../components/CartesBiens'
import GaleriePhotos from '../components/GaleriePhotos'
import MessageConfirmation from '../components/MessageConfirmation'

// Usage déduit du type de bien
const USAGES = {
  APPARTEMENT: 'Habitation', VILLA: 'Habitation', MAISON: 'Habitation',
  BUREAU: 'Professionnel', LOCAL_COMMERCIAL: 'Commercial', TERRAIN: 'Terrain',
}

// Message prérempli des demandes : référence et titre du bien
const messageInteret = (bien) =>
  `Bonjour, je suis intéressé(e) par le bien ${bien.reference} « ${bien.titre} ». Merci de me recontacter.`

// Fiche publique d'un bien : présentation, galerie, caractéristiques, description, détails, localisation,
// contact de l'agence, demande de visite et biens similaires
function BienDetails() {
  const { id } = useParams()
  const { donnees: bien, erreur } = useChargement(() => catalogueService.consulter(id), [id])

  if (erreur) {
    return (
      <div className="ss-fiche">
        <Alerte>{erreur.message}</Alerte>
        <Link to="/biens">Voir les biens disponibles</Link>
      </div>
    )
  }
  if (!bien) return <p>Chargement…</p>

  const vente = bien.typeOffre === 'VENTE'
  const terrain = bien.typeBien === 'TERRAIN'
  const lieu = [bien.codePostal, bien.ville].filter(Boolean).join(' ')
  const libelleSurface = terrain ? 'Surface du terrain' : 'Surface habitable'
  const essentiels = [
    { icone: 'surface', valeur: `${nombre(bien.superficie)} m²`, libelle: libelleSurface },
    bien.nombreChambres != null && { icone: 'lit', valeur: bien.nombreChambres, libelle: 'Chambres' },
    bien.nombrePieces != null && { icone: 'pieces', valeur: bien.nombrePieces, libelle: 'Pièces' },
    bien.nombreSallesBain != null && { icone: 'bain', valeur: bien.nombreSallesBain, libelle: 'Salles de bain' },
    bien.etage != null && { icone: 'etage', valeur: bien.etage === 0 ? 'RDC' : bien.etage, libelle: 'Étage' },
  ].filter(Boolean)

  return (
    <article className="ss-fiche">
      <nav className="ss-ariane" aria-label="Fil d'Ariane">
        <ol>
          <li><Link to="/">Accueil</Link></li>
          <li><Link to={`/biens?offre=${bien.typeOffre}`}>{vente ? 'Vente' : 'Location'}</Link></li>
          <li><Link to={`/biens?ville=${encodeURIComponent(bien.ville)}`}>{bien.ville}</Link></li>
          <li aria-current="page">{bien.titre}</li>
        </ol>
      </nav>

      <header className="ss-fiche-entete">
        <div>
          <p className="ss-fiche-etiquettes">
            <span className="ss-etiquette">{TYPES_BIEN[bien.typeBien]}</span>
            <span className={vente ? 'ss-etiquette ss-etiquette-vente' : 'ss-etiquette ss-etiquette-location'}>{TYPES_OFFRE[bien.typeOffre]}</span>
            <span className="ss-etiquette ss-etiquette-ref">Réf. {bien.reference}</span>
            {bien.prestige && <span className="ss-etiquette ss-etiquette-mise">Prestige</span>}
            {bien.opportunite && <span className="ss-etiquette ss-etiquette-mise">Opportunité</span>}
          </p>
          <h1>{bien.titre}</h1>
          <p className="ss-fiche-lieu"><Icone nom="lieu" /> {lieu} — Tunisie</p>
          <p className="ss-fiche-agence">Bien proposé par l'agence <strong>{AGENCE.nom}</strong></p>
        </div>
        <div className="ss-fiche-prix">
          <span>{vente ? 'Prix de vente' : 'Loyer mensuel'}</span>
          <strong>{prixCourt(bien)}</strong>
        </div>
      </header>

      <GaleriePhotos photos={bien.photos} titre={bien.titre} />

      <ul className="ss-essentiels" aria-label="Caractéristiques essentielles">
        {essentiels.map((e) => (
          <li key={e.libelle}><Icone nom={e.icone} taille={22} /><strong>{e.valeur}</strong><span>{e.libelle}</span></li>
        ))}
      </ul>

      <div className="ss-fiche-colonnes">
        <div className="ss-fiche-principal">
          <nav className="ss-onglets" aria-label="Rubriques du bien">
            <a href="#description">Description</a>
            <a href="#details">Détails</a>
            <a href="#localisation">Localisation</a>
          </nav>

          <section id="description" className="ss-rubrique">
            <h2>Description <span>du bien</span></h2>
            {bien.description
              ? <p className="ss-fiche-description">{bien.description}</p>
              : <p className="ss-vide">L'agence n'a pas encore rédigé de description pour ce bien.</p>}
            {bien.equipements.length > 0 && (
              <>
                <h3>Équipements</h3>
                <ul className="ss-equipements">
                  {bien.equipements.map((e) => <li key={e}><Icone nom="coche" taille={14} />{EQUIPEMENTS[e]}</li>)}
                </ul>
              </>
            )}
          </section>

          <section id="details" className="ss-rubrique">
            <h2>Toutes les informations <span>du bien</span></h2>
            <dl className="ss-tableau-details">
              <div><dt>Référence</dt><dd>{bien.reference}</dd></div>
              <div><dt>Transaction</dt><dd>{TYPES_OFFRE[bien.typeOffre]}</dd></div>
              <div><dt>Type</dt><dd>{TYPES_BIEN[bien.typeBien]}</dd></div>
              <div><dt>Usage</dt><dd>{USAGES[bien.typeBien]}</dd></div>
              {/* Le catalogue public ne montre que les biens disponibles */}
              <div><dt>Statut</dt><dd>{STATUTS.DISPONIBLE}</dd></div>
              <div><dt>Prix</dt><dd>{prixCourt(bien)}</dd></div>
              <div><dt>{libelleSurface}</dt><dd>{nombre(bien.superficie)} m²</dd></div>
              {bien.nombrePieces != null && <div><dt>Pièces</dt><dd>{bien.nombrePieces}</dd></div>}
              {bien.nombreChambres != null && <div><dt>Chambres</dt><dd>{bien.nombreChambres}</dd></div>}
              {bien.nombreSallesBain != null && <div><dt>Salles de bain</dt><dd>{bien.nombreSallesBain}</dd></div>}
              {bien.etage != null && <div><dt>Étage</dt><dd>{bien.etage === 0 ? 'Rez-de-chaussée' : bien.etage}</dd></div>}
              <div><dt>Localisation</dt><dd>{lieu}</dd></div>
              <div><dt>En ligne depuis le</dt><dd>{date(bien.dateMiseEnLigne)}</dd></div>
              <div><dt>Agence</dt><dd>{AGENCE.nom}</dd></div>
            </dl>
          </section>

          <section id="localisation" className="ss-rubrique">
            <h2>Localisation <span>du bien</span></h2>
            <p>
              <Icone nom="lieu" /> {lieu}, Tunisie. L'adresse exacte vous est communiquée par l'agence lors de la
              confirmation de votre visite.
            </p>
            <iframe className="ss-carte-plan" title={`Plan de situation : ${bien.ville}`} loading="lazy"
              referrerPolicy="no-referrer-when-downgrade"
              src={`https://maps.google.com/maps?q=${encodeURIComponent(`${lieu}, Tunisie`)}&z=13&output=embed`} />
            <p className="ss-liens-lieu">
              <Link to={`/biens?ville=${encodeURIComponent(bien.ville)}`} className="ss-voir-plus">
                Tous les biens à {bien.ville} <Icone nom="fleche" />
              </Link>
            </p>
          </section>
        </div>

        <aside className="ss-fiche-contact" aria-label="Contacter l'agence">
          <ContactAgence bien={bien} />
        </aside>
      </div>

      <section className="ss-interesse">
        <div>
          <h2>Vous êtes intéressé par ce bien ?</h2>
          <p>Planifiez une visite et découvrez ce bien en personne.</p>
        </div>
        <a href="#demande-visite" className="ss-bouton ss-bouton-accent" onClick={(e) => {
          e.preventDefault()
          const formulaire = document.getElementById('demande-visite')
          formulaire?.scrollIntoView({ behavior: 'smooth', block: 'center' })
          formulaire?.querySelector('input:not([readonly]), textarea, a')?.focus({ preventScroll: true })
        }}>
          <Icone nom="calendrier" taille={20} /> Demander une visite
        </a>
      </section>

      <BiensSimilaires bien={bien} />
    </article>
  )
}

// Carte de contact : agence responsable, appel, WhatsApp et demande de visite
function ContactAgence({ bien }) {
  return (
    <div className="ss-contact-carte">
      <p className="ss-contact-surtitre">Agence du bien</p>
      <h2>{AGENCE.nom}</h2>
      <p className="ss-contact-ligne"><Icone nom="lieu" />{AGENCE.adresse}</p>
      <p className="ss-contact-ligne"><Icone nom="telephone" /><a href={lienTelephone(AGENCE.telephones[0])}>{AGENCE.telephones[0]}</a></p>
      <div className="ss-contact-boutons">
        <a className="ss-bouton ss-bouton-primaire" href={lienTelephone(AGENCE.telephones[0])}>
          <Icone nom="telephone" /> Appeler
        </a>
        {AGENCE.whatsapp && (
          <a className="ss-bouton ss-bouton-whatsapp" href={lienWhatsapp(messageInteret(bien))} target="_blank" rel="noopener noreferrer">
            <Icone nom="whatsapp" /> WhatsApp
          </a>
        )}
      </div>
      <DemandeVisite bien={bien} />
    </div>
  )
}

// Demande de visite : réservée aux clients connectés (identité reprise du profil) ; l'agence confirme le créneau
function DemandeVisite({ bien }) {
  const { utilisateur } = useAuth()

  if (utilisateur === undefined) return null
  if (utilisateur === null) {
    return (
      <div className="ss-demande" id="demande-visite">
        <h3>Demander une visite</h3>
        <p>Connectez-vous à votre espace client pour demander une visite : l'agence vous confirme le créneau.</p>
        <div className="ss-contact-boutons">
          <Link className="ss-bouton ss-bouton-accent" to="/connexion">Se connecter</Link>
          <Link className="ss-bouton ss-bouton-clair" to="/inscription">Créer un compte</Link>
        </div>
      </div>
    )
  }
  if (utilisateur.role !== 'CLIENT') {
    return (
      <div className="ss-demande" id="demande-visite">
        <h3>Compte professionnel</h3>
        <p>Les demandes de visite se font depuis un compte client.</p>
        <Link className="ss-voir-plus" to={`/espace-pro/biens/${bien.id}`}>Voir ce bien dans l'espace pro <Icone nom="fleche" /></Link>
      </div>
    )
  }
  return <FormulaireVisite bien={bien} />
}

function FormulaireVisite({ bien }) {
  const { donnees: profil } = useChargement(utilisateurService.monProfil, [])
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const [soumise, setSoumise] = useState(false)
  const fermer = useCallback(() => setSoumise(false), [])

  // Après l'envoi, on reste sur la fiche : message de confirmation et formulaire remis à zéro
  async function demander(e) {
    e.preventDefault()
    const formulaire = e.target
    const { dateHeure, message } = lireFormulaire(formulaire)
    setEnvoi(true)
    setErreur(null)
    try {
      await visiteService.demander({ bienId: bien.id, dateHeure, message })
      formulaire.reset()
      setSoumise(true)
    } catch (err) {
      setErreur(err)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <>
    {soumise && (
      <MessageConfirmation titre="Demande soumise"
        texte="L'agence vous confirmera le créneau de visite dans votre espace client."
        lien="/mon-espace/visites" libelleLien="Voir mes demandes" onFermer={fermer} />
    )}
    <form className="ss-demande" id="demande-visite" onSubmit={demander}>
      <h3>Demander une visite</h3>
      {/* Identité du compte, modifiable depuis le profil ; sans attribut name, elle n'est pas envoyée */}
      <Champ label="Nom et prénom" value={profil ? `${profil.prenom} ${profil.nom}` : ''} readOnly />
      <Champ label="E-mail" type="email" value={profil?.email ?? ''} readOnly />
      <Champ label="Téléphone" type="tel" value={profil?.telephone ?? ''} readOnly />
      <p className="ss-demande-note"><Link to="/mon-espace/profil">Modifier mes coordonnées</Link></p>
      <Champ label="Date et heure souhaitées" name="dateHeure" type="datetime-local" required min={champDateHeure()}
        erreur={erreur?.champs.dateHeure} />
      <Champ label="Message" name="message" lignes="4" maxLength="1000" defaultValue={messageInteret(bien)}
        erreur={erreur?.champs.message} />
      <Alerte>{erreur?.message}</Alerte>
      <button className="ss-bouton ss-bouton-accent" disabled={envoi}>
        <Icone nom="calendrier" taille={18} /> Demander une visite
      </button>
    </form>
    </>
  )
}

// Même type de bien et même offre en priorité, puis même offre ; jamais le bien affiché
function BiensSimilaires({ bien }) {
  const { donnees: similaires } = useChargement(async () => {
    const [proches, autres] = await Promise.all([
      catalogueService.rechercher({ type: bien.typeBien, offre: bien.typeOffre, size: 4 }),
      catalogueService.rechercher({ offre: bien.typeOffre, size: 7 }),
    ])
    const vus = new Set([bien.id])
    return [...proches.content, ...autres.content].filter((b) => !vus.has(b.id) && vus.add(b.id)).slice(0, 3)
  }, [bien.id])

  if (!similaires?.length) return null
  return (
    <section className="ss-similaires">
      <p className="ss-surtitre">À découvrir aussi</p>
      <h2>Biens similaires</h2>
      <ul className="ss-grille">
        {similaires.map((b) => <li key={b.id}><CarteBien bien={b} /></li>)}
      </ul>
    </section>
  )
}

export default BienDetails
