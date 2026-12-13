import Alerte from '../../components/Alerte'
import { Link } from 'react-router'
import BadgeActif from '../../components/BadgeActif'
import Pagination from '../../components/Pagination'
import { utilisateurService } from '../../services/utilisateurService'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

// Liste des comptes clients (utilisateurs au rôle CLIENT), en lecture seule.
function Clients() {
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur } = useChargement(() => utilisateurService.clients(filtres), [cle])

  return (
    <>
      <h1>Clients</h1>
      <Alerte>{erreur?.message}</Alerte>
      {donnees && (donnees.content.length === 0 ? (
        <p className="vide">Aucun client inscrit.</p>
      ) : (
        <>
          <table>
            <thead><tr><th>Nom</th><th>CIN</th><th>Email</th><th>Téléphone</th><th>État</th><th>Inscrit le</th><th>Historique</th></tr></thead>
            <tbody>
              {donnees.content.map((client) => (
                <tr key={client.id}>
                  <td>{client.prenom} {client.nom}</td>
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
