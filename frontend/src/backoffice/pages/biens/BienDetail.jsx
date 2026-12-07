import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeStatut from '../../../components/BadgeStatut'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Champ from '../../../components/Champ'
import { bienService } from '../../../services/bienService'
import { date, prix, surface, TYPES_BIEN, TYPES_OFFRE } from '../../../utils/format'
import { useAuth } from '../../../contexts/AuthContext'
import { useChargement } from '../../../utils/useChargement'

const PHOTOS_MAX = 10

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

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!bien) return <p>Chargement…</p>

  // Exécute une action qui renvoie le bien à jour
  async function executer(action, texte) {
    try {
      remplacer(await action())
      setMessage({ type: 'succes', texte })
      return true
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.champs?.url ?? err.message })
      return false
    }
  }

  async function ajouterPhoto(e) {
    e.preventDefault()
    const formulaire = e.target
    const url = formulaire.elements.url.value.trim()
    if (await executer(() => bienService.ajouterPhoto(id, url), 'Photo ajoutée.')) formulaire.reset()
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

      <div className="actions">
        {bien.transitionsPossibles.map((statut) => (
          <button key={statut} type="button"
            onClick={() => executer(() => bienService.changerStatut(id, statut), 'Le statut a été modifié.')}>
            {libelleTransition(bien.statut, statut)}
          </button>
        ))}
        <Link className="bouton" to={`/espace-pro/biens/${id}/modifier`}>Modifier</Link>
        {utilisateur.role === 'ADMIN' && (
          <BoutonConfirmation className="danger" onConfirm={supprimer} question={`Supprimer le bien ${bien.reference} ?`}>
            Supprimer
          </BoutonConfirmation>
        )}
      </div>

      <section>
        <h2>Caractéristiques</h2>
        <dl className="details">
          <div><dt>Type</dt><dd>{TYPES_BIEN[bien.typeBien]}</dd></div>
          <div><dt>Offre</dt><dd>{TYPES_OFFRE[bien.typeOffre]}</dd></div>
          <div><dt>Superficie</dt><dd>{surface(bien.superficie)}</dd></div>
          <div><dt>Pièces</dt><dd>{bien.nombrePieces ?? '-'}</dd></div>
          <div><dt>Chambres</dt><dd>{bien.nombreChambres ?? '-'}</dd></div>
          <div><dt>Étage</dt><dd>{bien.etage ?? '-'}</dd></div>
          <div><dt>Adresse</dt><dd>{adresse}</dd></div>
          <div><dt>Mise en ligne</dt><dd>{date(bien.dateMiseEnLigne)}</dd></div>
          <div><dt>Propriétaire</dt><dd><Link to={`/espace-pro/proprietaires/${bien.proprietaire.id}`}>{bien.proprietaire.nomComplet}</Link></dd></div>
          <div><dt>Visites</dt><dd>{bien.visitable ? 'Possibles' : 'Impossibles'}</dd></div>
          <div><dt>Contrat</dt><dd>{bien.contractualisable ? 'Possible' : 'Impossible'}</dd></div>
        </dl>
        {bien.description && <p className="description">{bien.description}</p>}
      </section>

      <section>
        <h2>Photos ({bien.photos.length}/{PHOTOS_MAX})</h2>
        <ul className="photos">
          {bien.photos.map((url, i) => (
            <li key={url}>
              <img src={url} alt={`Photo ${i + 1} du bien`} loading="lazy" />
              <BoutonConfirmation question="Retirer cette photo ?"
                onConfirm={() => executer(() => bienService.retirerPhoto(id, url), 'Photo retirée.')}>
                Retirer
              </BoutonConfirmation>
            </li>
          ))}
        </ul>
        {bien.photos.length < PHOTOS_MAX && (
          <form className="ligne" onSubmit={ajouterPhoto}>
            <Champ label="Adresse (URL) de la photo" name="url" type="url" required maxLength="500" placeholder="https://" />
            <button>Ajouter la photo</button>
          </form>
        )}
      </section>
    </>
  )
}

export default BienDetail
