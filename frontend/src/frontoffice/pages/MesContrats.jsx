import { useState } from 'react'
import Alerte from '../../components/Alerte'
import Pagination from '../../components/Pagination'
import TableauContrats from '../../components/TableauContrats'
import { contratService } from '../../services/contratService'
import { useChargement } from '../../utils/useChargement'

// Contrats signés du client connecté
function MesContrats() {
  const [page, setPage] = useState(0)
  const { donnees, erreur } = useChargement(() => contratService.mesContrats(page), [page])

  return (
    <>
      <h1>Mes contrats</h1>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && <p className="vide">Vous n'avez aucun contrat signé pour le moment.</p>}
      {donnees?.content.length > 0 && (
        <TableauContrats contrats={donnees.content} sansClient lien={(contrat) => `/mon-espace/contrats/${contrat.id}`} />
      )}
      {donnees && <Pagination resultat={donnees} onChange={setPage} />}
    </>
  )
}

export default MesContrats
