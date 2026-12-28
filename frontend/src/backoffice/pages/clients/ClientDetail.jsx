import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeActif from '../../../components/BadgeActif'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Pagination from '../../../components/Pagination'
import TableauContrats from '../../../components/TableauContrats'
import TableauVisites from '../../../components/TableauVisites'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { contratService } from '../../../services/contratService'
import { utilisateurService } from '../../../services/utilisateurService'
import { visiteService } from '../../../services/visiteService'
import { useChargement } from '../../../utils/useChargement'

// Fiche d'un client : coordonnées, visites et contrats
function ClientDetail() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const [pageVisites, setPageVisites] = useState(0)
  const [pageContrats, setPageContrats] = useState(0)
  const { donnees: client, erreur, remplacer } = useChargement(() => utilisateurService.client(id), [id])
  const { donnees: visites, erreur: erreurVisites } = useChargement(
    () => visiteService.rechercher({ clientId: id, page: pageVisites, size: 10 }), [id, pageVisites])
  const { donnees: contrats, erreur: erreurContrats } = useChargement(
    () => contratService.rechercher({ clientId: id, page: pageContrats, size: 10 }), [id, pageContrats])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!client) return <p>Chargement…</p>

  const nomComplet = `${client.prenom} ${client.nom}`

  async function changerActivation() {
    try {
      const misAJour = await (client.actif ? utilisateurService.desactiver(id) : utilisateurService.activer(id))
      remplacer(misAJour)
      setMessage({ type: 'succes', texte: misAJour.actif ? 'Client activé.' : 'Client désactivé.' })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function supprimer() {
    try {
      await utilisateurService.supprimerClient(id)
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
      return
    }
    // Un client qui a des visites ou des contrats est désactivé au lieu d'être supprimé
    try {
      remplacer(await utilisateurService.client(id))
      setMessage({ type: 'succes', texte: 'Ce client a des visites ou des contrats : il a été désactivé.' })
    } catch {
      naviguer('/espace-pro/clients', { state: { message: `${nomComplet} a été supprimé.` } })
    }
  }

  return (
    <>
      <Link to="/espace-pro/clients">Retour aux clients</Link>
      <div className="entete">
        <div>
          <h1>{nomComplet}</h1>
          <p className="sous-titre">Client <BadgeActif actif={client.actif} /></p>
        </div>
        {!lectureSeule(utilisateur) && <div className="actions">
          <Link className="bouton" to={`/espace-pro/clients/${id}/modifier`}>Modifier</Link>
          {/* L'activation et la suppression d'un compte sont réservées à l'administrateur */}
          {utilisateur.role === 'ADMIN' && (
            <>
              <button type="button" onClick={changerActivation}>{client.actif ? 'Désactiver' : 'Activer'}</button>
              <BoutonConfirmation className="danger" onConfirm={supprimer}
                question={`Supprimer ${nomComplet} ? S'il a des visites ou des contrats, il sera seulement désactivé.`}>
                Supprimer
              </BoutonConfirmation>
            </>
          )}
        </div>}
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>

      <section>
        <h2>Coordonnées</h2>
        <dl className="details">
          <div><dt>Téléphone</dt><dd>{client.telephone ?? '-'}</dd></div>
          <div><dt>Email</dt><dd>{client.email}</dd></div>
          <div><dt>CIN</dt><dd>{client.cin ?? '-'}</dd></div>
          <div><dt>Inscription</dt><dd>{new Date(client.dateCreation).toLocaleDateString('fr-FR')}</dd></div>
        </dl>
      </section>

      <section>
        <h2>Visites</h2>
        {utilisateur.role === 'AGENT' && (
          <p className="discret">Vous voyez vos visites et les demandes en attente, pas les visites de vos collègues.</p>
        )}
        <Alerte>{erreurVisites?.message}</Alerte>
        {visites?.content.length === 0 && <p className="vide">Aucune visite à afficher.</p>}
        {visites?.content.length > 0 && <TableauVisites visites={visites.content} sansClient />}
        {visites && <Pagination resultat={visites} onChange={setPageVisites} />}
      </section>

      <section>
        <h2>Contrats</h2>
        <Alerte>{erreurContrats?.message}</Alerte>
        {contrats?.content.length === 0 && <p className="vide">Aucun contrat pour ce client.</p>}
        {contrats?.content.length > 0 && <TableauContrats contrats={contrats.content} sansClient />}
        {contrats && <Pagination resultat={contrats} onChange={setPageContrats} />}
        <p>
          <Link to={`/espace-pro/paiements/journal?${new URLSearchParams({ clientId: id, client: nomComplet })}`}>
            Voir ses paiements
          </Link>
        </p>
      </section>
    </>
  )
}

export default ClientDetail
