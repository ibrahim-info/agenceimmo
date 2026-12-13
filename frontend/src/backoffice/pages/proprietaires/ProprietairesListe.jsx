import { Link, useLocation } from 'react-router'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import Alerte from '../../../components/Alerte'
import BadgeActif from '../../../components/BadgeActif'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import { proprietaireService } from '../../../services/proprietaireService'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

function ProprietairesListe() {
  const message = useLocation().state?.message
  const { utilisateur } = useAuth()
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur } = useChargement(() => proprietaireService.rechercher(filtres), [cle])

  return (
    <>
      <div className="entete">
        <h1>Propriétaires</h1>
        <div className="actions">
          <Link className="bouton" to="/espace-pro/proprietaires/classement">Classement par nombre de biens</Link>
          {!lectureSeule(utilisateur) && (
            <Link className="bouton principal" to="/espace-pro/proprietaires/nouveau">Ajouter un propriétaire</Link>
          )}
        </div>
      </div>
      <Alerte type="succes">{message}</Alerte>

      <div className="filtres" role="search">
        <Champ label="Recherche" type="search" placeholder="Nom, prénom ou raison sociale" value={filtres.q ?? ''}
          onChange={(e) => modifier('q', e.target.value)} />
        <Champ label="État" vide="Tous" options={{ true: 'Actifs', false: 'Inactifs' }} value={filtres.actif ?? ''}
          onChange={(e) => modifier('actif', e.target.value)} />
      </div>

      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && (
        <p className="vide">{cle ? 'Aucun propriétaire ne correspond à cette recherche.' : 'Aucun propriétaire enregistré pour le moment.'}</p>
      )}
      {donnees?.content.length > 0 && (
        <table>
          <thead><tr><th>Nom</th><th>Type</th><th>Téléphone</th><th>Email</th><th>État</th></tr></thead>
          <tbody>
            {donnees.content.map((p) => (
              <tr key={p.id}>
                <td><Link to={`/espace-pro/proprietaires/${p.id}`}>{p.nomComplet}</Link></td>
                <td data-label="Type">{p.typePersonne === 'MORALE' ? 'Société' : 'Particulier'}</td>
                <td data-label="Téléphone">{p.telephone}</td>
                <td data-label="Email">{p.email ?? '-'}</td>
                <td data-label="État"><BadgeActif actif={p.actif} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default ProprietairesListe
