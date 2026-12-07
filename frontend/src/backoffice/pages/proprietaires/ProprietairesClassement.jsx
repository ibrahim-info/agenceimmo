import { useState } from 'react'
import { Link } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeActif from '../../../components/BadgeActif'
import Pagination from '../../../components/Pagination'
import { proprietaireService } from '../../../services/proprietaireService'
import { useChargement } from '../../../utils/useChargement'

function ProprietairesClassement() {
  const [page, setPage] = useState(0)
  const { donnees, erreur } = useChargement(() => proprietaireService.classement(page), [page])

  return (
    <>
      <Link to="/espace-pro/proprietaires">Retour aux propriétaires</Link>
      <h1>Classement par nombre de biens</h1>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees && (
        <>
          <table>
            <thead><tr><th>Propriétaire</th><th className="nombre">Biens</th><th>État</th></tr></thead>
            <tbody>
              {donnees.content.map((p) => (
                <tr key={p.id}>
                  <td><Link to={`/espace-pro/proprietaires/${p.id}`}>{p.nomComplet}</Link></td>
                  <td data-label="Biens" className="nombre">{p.nombreBiens}</td>
                  <td data-label="État"><BadgeActif actif={p.actif} /></td>
                </tr>
              ))}
            </tbody>
          </table>
          <Pagination resultat={donnees} onChange={setPage} />
        </>
      )}
    </>
  )
}

export default ProprietairesClassement
