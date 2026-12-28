import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeStatut from '../../../components/BadgeStatut'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import TableauContrats from '../../../components/TableauContrats'
import TableauVisites from '../../../components/TableauVisites'
import { urlPhoto } from '../../../services/api'
import { bienService } from '../../../services/bienService'
import { contratService } from '../../../services/contratService'
import { visiteService } from '../../../services/visiteService'
import { carteDuBien } from '../../../utils/carte'
import { date, equipements, prix, surface, TYPES_BIEN, TYPES_OFFRE } from '../../../utils/format'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { useChargement } from '../../../utils/useChargement'

const PHOTOS_MAX = 10
const TAILLE_MAX = 5 * 1024 * 1024 // 5 Mo, comme le serveur

function libelleTransition(actuel, suivant) {
  if (suivant === 'RESERVE') return 'Réserver'
  if (suivant === 'RETIRE') return 'Retirer du marché'
  return actuel === 'RESERVE' ? "Annuler l'option" : 'Remettre sur le marché'
}

function BienDetail() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const { donnees: bien, erreur, remplacer } = useChargement(() => bienService.consulter(id), [id])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })
  const [pageContrats, setPageContrats] = useState(0)
  const { donnees: contrats, erreur: erreurContrats } = useChargement(
    () => contratService.rechercher({ bienId: id, page: pageContrats }), [id, pageContrats])
  // Historique des visites du bien, de la plus récente à la plus ancienne
  const { donnees: visites, erreur: erreurVisites } = useChargement(() => visiteService.duBien(id), [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!bien) return <p>Chargement…</p>

  // Exécute une action qui renvoie le bien à jour
  async function executer(action, texte) {
    try {
      remplacer(await action())
      setMessage({ type: 'succes', texte })
      return true
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.champs?.url ?? err.champs?.fichier ?? err.message })
      return false
    }
  }

  async function ajouterPhoto(e) {
    e.preventDefault()
    const formulaire = e.target
    const url = formulaire.elements.url.value.trim()
    if (await executer(() => bienService.ajouterPhoto(id, url), 'Photo ajoutée.')) formulaire.reset()
  }

  // Photo choisie sur l'ordinateur
  async function envoyerPhoto(e) {
    e.preventDefault()
    const formulaire = e.target
    const fichier = formulaire.elements.fichier.files[0]
    if (fichier.size > TAILLE_MAX) {
      setMessage({ type: 'erreur', texte: 'La photo ne doit pas dépasser 5 Mo.' })
      return
    }
    if (await executer(() => bienService.envoyerPhoto(id, fichier), 'Photo ajoutée.')) formulaire.reset()
  }

  async function supprimer() {
    try {
      await bienService.supprimer(id)
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
      return
    }
    // Un bien avec un historique est retiré du marché au lieu d'être supprimé
    try {
      remplacer(await bienService.consulter(id))
      setMessage({ type: 'succes', texte: 'Ce bien a un historique : il a été retiré du marché.' })
    } catch {
      naviguer('/espace-pro/biens', { state: { message: `Le bien ${bien.reference} a été supprimé.` } })
    }
  }

  // Un agent ne consulte que ses visites et les demandes en attente ; celles de ses collègues restent visibles ici
  const lienVisite = (visite) => (utilisateur.role === 'AGENT' && visite.agent && visite.agent.id !== utilisateur.id
    ? null : `/espace-pro/visites/${visite.id}`)

  const adresse = [bien.adresse, [bien.codePostal, bien.ville].filter(Boolean).join(' ')].filter(Boolean).join(', ')

  return (
    <>
      <Link to="/espace-pro/biens">Retour aux biens</Link>
      <div className="entete">
        <div>
          <h1>{bien.titre}</h1>
          <p className="sous-titre">{bien.reference} <BadgeStatut statut={bien.statut} /></p>
        </div>
        <p className="prix">{prix(bien)}</p>
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>

      {!lectureSeule(utilisateur) && <div className="actions">
        {bien.transitionsPossibles.map((statut) => (
          <button key={statut} type="button"
            onClick={() => executer(() => bienService.changerStatut(id, statut), 'Le statut a été modifié.')}>
            {libelleTransition(bien.statut, statut)}
          </button>
        ))}
        <Link className="bouton" to={`/espace-pro/biens/${id}/modifier`}>Modifier</Link>
        {bien.visitable && (
          <Link className="bouton" to={`/espace-pro/visites/nouvelle?bienId=${id}`}>Planifier une visite</Link>
        )}
        {bien.contractualisable && utilisateur.role === 'AGENT' && (
          <Link className="bouton" to={`/espace-pro/contrats/nouveau?bienId=${id}`}>Établir un contrat</Link>
        )}
        {utilisateur.role === 'ADMIN' && (
          <BoutonConfirmation className="danger" onConfirm={supprimer} question={`Supprimer le bien ${bien.reference} ?`}>
            Supprimer
          </BoutonConfirmation>
        )}
      </div>}

      <section>
        <h2>Caractéristiques</h2>
        <dl className="details">
          <div><dt>Type</dt><dd>{TYPES_BIEN[bien.typeBien]}</dd></div>
          <div><dt>Offre</dt><dd>{TYPES_OFFRE[bien.typeOffre]}</dd></div>
          <div><dt>Superficie</dt><dd>{surface(bien.superficie)}</dd></div>
          <div><dt>Pièces</dt><dd>{bien.nombrePieces ?? '-'}</dd></div>
          <div><dt>Chambres</dt><dd>{bien.nombreChambres ?? '-'}</dd></div>
          <div><dt>Étage</dt><dd>{bien.etage ?? '-'}</dd></div>
          <div><dt>Salles de bain</dt><dd>{bien.nombreSallesBain ?? '-'}</dd></div>
          <div><dt>Équipements</dt><dd>{equipements(bien.equipements)}</dd></div>
          <div><dt>Mise en avant</dt><dd>{[bien.opportunite && 'Meilleures opportunités', bien.prestige && 'Biens de prestige'].filter(Boolean).join(', ') || '-'}</dd></div>
          <div><dt>Adresse</dt><dd>{adresse}</dd></div>
          <div>
            <dt>Emplacement sur la carte</dt>
            <dd>{bien.emplacement ?? 'Ville seulement'} (<a href={carteDuBien(bien).lien} target="_blank" rel="noopener noreferrer">voir la carte</a>)</dd>
          </div>
          <div><dt>Mise en ligne</dt><dd>{date(bien.dateMiseEnLigne)}</dd></div>
          <div><dt>Propriétaire</dt><dd><Link to={`/espace-pro/proprietaires/${bien.proprietaire.id}`}>{bien.proprietaire.nomComplet}</Link></dd></div>
          <div><dt>Visites</dt><dd>{bien.visitable ? 'Possibles' : 'Impossibles'}</dd></div>
          <div><dt>Contrat</dt><dd>{bien.contractualisable ? 'Possible' : 'Impossible'}</dd></div>
        </dl>
        {bien.description && <p className="description">{bien.description}</p>}
      </section>

      <section>
        <h2>Visites</h2>
        <Alerte>{erreurVisites?.message}</Alerte>
        {visites?.length === 0 && <p className="vide">Aucune visite pour ce bien.</p>}
        {visites?.length > 0 && <TableauVisites visites={visites} lien={lienVisite} />}
      </section>

      <section>
        <h2>Contrats</h2>
        <Alerte>{erreurContrats?.message}</Alerte>
        {contrats?.content.length === 0 && <p className="vide">Aucun contrat pour ce bien.</p>}
        {contrats?.content.length > 0 && <TableauContrats contrats={contrats.content} />}
        {contrats && <Pagination resultat={contrats} onChange={setPageContrats} />}
      </section>

      <section>
        <h2>Photos ({bien.photos.length}/{PHOTOS_MAX})</h2>
        <ul className="photos">
          {bien.photos.map((url, i) => (
            <li key={url}>
              <img src={urlPhoto(url)} alt={`Photo ${i + 1} du bien`} loading="lazy" />
              {!lectureSeule(utilisateur) && (
                <BoutonConfirmation question="Retirer cette photo ?"
                  onConfirm={() => executer(() => bienService.retirerPhoto(id, url), 'Photo retirée.')}>
                  Retirer
                </BoutonConfirmation>
              )}
            </li>
          ))}
        </ul>
        {bien.photos.length < PHOTOS_MAX && !lectureSeule(utilisateur) && (
          <>
            <form className="ligne" onSubmit={envoyerPhoto}>
              <Champ label="Photo depuis l'ordinateur (JPEG, PNG, GIF ou WebP, 5 Mo maximum)" name="fichier" type="file"
                required accept="image/jpeg,image/png,image/gif,image/webp" />
              <button>Envoyer la photo</button>
            </form>
            <form className="ligne" onSubmit={ajouterPhoto}>
              <Champ label="Ou adresse (URL) d'une photo en ligne" name="url" type="url" required maxLength="500" placeholder="https://" />
              <button>Ajouter la photo</button>
            </form>
          </>
        )}
      </section>
    </>
  )
}

export default BienDetail
