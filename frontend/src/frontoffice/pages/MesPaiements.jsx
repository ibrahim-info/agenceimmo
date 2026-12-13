import { useState } from 'react'
import Alerte from '../../components/Alerte'
import Pagination from '../../components/Pagination'
import TableauPaiements from '../../components/TableauPaiements'
import { paiementService } from '../../services/paiementService'
import { useChargement } from '../../utils/useChargement'

// Historique des paiements du client connecté, tous contrats confondus, avec leurs reçus
function MesPaiements() {
  const [page, setPage] = useState(0)
  const { donnees, erreur } = useChargement(() => paiementService.mesPaiements(page), [page])

  return (
    <>
      <h1>Mes paiements</h1>
      <p className="sous-titre">Les paiements sont enregistrés par l'agence ; chacun a son reçu, que vous pouvez imprimer.</p>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucun paiement enregistré pour le moment.</p>}
      {donnees?.content.length > 0 && (
        <TableauPaiements paiements={donnees.content} sansClient
          lienRecu={(p) => `/mon-espace/paiements/${p.id}/recu`} lienContrat={(p) => `/mon-espace/contrats/${p.contrat.id}`} />
      )}
      {donnees && <Pagination resultat={donnees} onChange={setPage} />}
    </>
  )
}

export default MesPaiements
