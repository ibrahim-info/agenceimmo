import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeActif from '../../../components/BadgeActif'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Pagination from '../../../components/Pagination'
import TableauBiens from '../../../components/TableauBiens'
import { proprietaireService } from '../../../services/proprietaireService'
import { date } from '../../../utils/format'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { useChargement } from '../../../utils/useChargement'

function ProprietaireDetail() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const [page, setPage] = useState(0)
  const { donnees: proprietaire, erreur, remplacer } = useChargement(() => proprietaireService.consulter(id), [id])
  const { donnees: biens, erreur: erreurBiens } = useChargement(() => proprietaireService.biens(id, page), [id, page])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!proprietaire) return <p>Chargement…</p>

  async function changerActivation() {
    try {
      const misAJour = await (proprietaire.actif ? proprietaireService.desactiver(id) : proprietaireService.activer(id))
      remplacer(misAJour)
      setMessage({ type: 'succes', texte: misAJour.actif ? 'Propriétaire activé.' : 'Propriétaire désactivé.' })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function supprimer() {
    try {
      await proprietaireService.supprimer(id)
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
      return
    }
    // Un propriétaire qui possède des biens est désactivé au lieu d'être supprimé
    try {
      remplacer(await proprietaireService.consulter(id))
      setMessage({ type: 'succes', texte: 'Ce propriétaire possède des biens : il a été désactivé.' })
    } catch {
      naviguer('/espace-pro/proprietaires', { state: { message: `${proprietaire.nomComplet} a été supprimé.` } })
    }
  }

  const physique = proprietaire.typePersonne === 'PHYSIQUE'

  return (
    <>
      <Link to="/espace-pro/proprietaires">Retour aux propriétaires</Link>
      <div className="entete">
        <div>
          <h1>{proprietaire.nomComplet}</h1>
          <p className="sous-titre">{physique ? 'Particulier' : 'Société'} <BadgeActif actif={proprietaire.actif} /></p>
        </div>
        {!lectureSeule(utilisateur) && <div className="actions">
          <button type="button" onClick={changerActivation}>{proprietaire.actif ? 'Désactiver' : 'Activer'}</button>
          <Link className="bouton" to={`/espace-pro/proprietaires/${id}/modifier`}>Modifier</Link>
          {utilisateur.role === 'ADMIN' && (
            <BoutonConfirmation className="danger" onConfirm={supprimer} question={`Supprimer ${proprietaire.nomComplet} ?`}>
              Supprimer
            </BoutonConfirmation>
          )}
        </div>}
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>

      <section>
        <h2>Coordonnées</h2>
        <dl className="details">
          <div><dt>Téléphone</dt><dd>{proprietaire.telephone}</dd></div>
          <div><dt>Email</dt><dd>{proprietaire.email ?? '-'}</dd></div>
          <div><dt>Adresse</dt><dd>{proprietaire.adresse ?? '-'}</dd></div>
          <div>
            <dt>{physique ? 'CIN' : 'Matricule fiscal'}</dt>
            <dd>{(physique ? proprietaire.cin : proprietaire.matriculeFiscal) ?? '-'}</dd>
          </div>
          <div><dt>Inscription</dt><dd>{date(proprietaire.dateInscription)}</dd></div>
        </dl>
      </section>

      <section>
        <h2>Biens associés</h2>
        <Alerte>{erreurBiens?.message}</Alerte>
        {biens?.content.length === 0 && <p className="vide">Aucun bien associé.</p>}
        {biens?.content.length > 0 && <TableauBiens biens={biens.content} />}
        {biens && <Pagination resultat={biens} onChange={setPage} />}
      </section>
    </>
  )
}

export default ProprietaireDetail
