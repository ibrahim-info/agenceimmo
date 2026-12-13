import { useState } from 'react'
import { Link, useLocation } from 'react-router'
import Alerte from '../../components/Alerte'
import Pagination from '../../components/Pagination'
import TableauVisites from '../../components/TableauVisites'
import { visiteService } from '../../services/visiteService'
import { useChargement } from '../../utils/useChargement'

// Demandes et visites du client connecté
function MesVisites() {
  const message = useLocation().state?.message
  const [page, setPage] = useState(0)
  const { donnees, erreur } = useChargement(() => visiteService.mesVisites(page), [page])

  return (
    <>
      <div className="entete">
        <h1>Mes visites</h1>
        <Link className="bouton principal" to="/biens">Trouver un bien à visiter</Link>
      </div>
      <Alerte type="succes">{message}</Alerte>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && (
        <p className="vide">Vous n'avez demandé aucune visite. Choisissez un bien et proposez un créneau depuis sa fiche.</p>
      )}
      {donnees?.content.length > 0 && (
        <TableauVisites visites={donnees.content} sansClient lien={(visite) => `/mon-espace/visites/${visite.id}`} />
      )}
      {donnees && <Pagination resultat={donnees} onChange={setPage} />}
    </>
  )
}

export default MesVisites
