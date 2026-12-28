import Alerte from '../../components/Alerte'
import { Link, useLocation } from 'react-router'
import BadgeActif from '../../components/BadgeActif'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { lectureSeule, useAuth } from '../../contexts/AuthContext'
import { utilisateurService } from '../../services/utilisateurService'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

// Liste des comptes clients (utilisateurs au rôle CLIENT)
function Clients() {
  const message = useLocation().state?.message
  const { utilisateur } = useAuth()
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur } = useChargement(() => utilisateurService.clients(filtres), [cle])

  return (
    <>
      <div className="entete">
        <h1>Clients</h1>
        {!lectureSeule(utilisateur) && (
          <div className="actions">
            <Link className="bouton principal" to="/espace-pro/clients/nouveau">Ajouter un client</Link>
          </div>
        )}
      </div>
      <Alerte type="succes">{message}</Alerte>

      <div className="filtres" role="search">
        <Champ label="Recherche" type="search" placeholder="Nom, prénom, email ou CIN" value={filtres.q ?? ''}
          onChange={(e) => modifier('q', e.target.value)} />
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {donnees && (donnees.content.length === 0 ? (
        <p className="vide">{filtres.q ? 'Aucun client ne correspond à cette recherche.' : 'Aucun client inscrit.'}</p>
      ) : (
        <>
          <table>
            <thead><tr><th>Nom</th><th>CIN</th><th>Email</th><th>Téléphone</th><th>État</th><th>Inscrit le</th><th>Historique</th></tr></thead>
            <tbody>
              {donnees.content.map((client) => (
                <tr key={client.id}>
                  <td><Link to={`/espace-pro/clients/${client.id}`}>{client.prenom} {client.nom}</Link></td>
                  <td data-label="CIN">{client.cin ?? '—'}</td>
                  <td data-label="Email">{client.email}</td>
                  <td data-label="Téléphone">{client.telephone ?? '—'}</td>
                  <td data-label="État"><BadgeActif actif={client.actif} /></td>
                  <td data-label="Inscrit le">{new Date(client.dateCreation).toLocaleDateString('fr-FR')}</td>
                  <td>
                    <Link to={`/espace-pro/paiements/journal?${new URLSearchParams({ clientId: client.id, client: `${client.prenom} ${client.nom}` })}`}>
                      Paiements
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />
        </>
      ))}
    </>
  )
}

export default Clients
