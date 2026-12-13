import { useState } from 'react'
import { Link } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import TableauPaiements from '../../../components/TableauPaiements'
import { paiementService } from '../../../services/paiementService'
import { TYPES_PAIEMENT } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

// Journal des paiements reçus, filtrable et exportable en CSV. « clientId » (et « client », son nom)
// arrive depuis la liste des clients : c'est l'historique des paiements de ce client.
function JournalPaiements() {
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { client: nomClient, ...criteres } = filtres
  const { donnees, erreur } = useChargement(() => paiementService.journal(criteres), [cle])
  const [erreurExport, setErreurExport] = useState(null)
  const filtre = (nom) => ({ value: filtres[nom] ?? '', onChange: (e) => modifier(nom, e.target.value) })

  async function exporter() {
    setErreurExport(null)
    const { page, ...sansPage } = criteres
    try {
      await paiementService.exporter(sansPage)
    } catch (err) {
      setErreurExport(err.champs?.du ?? err.message)
    }
  }

  return (
    <>
      <Link to="/espace-pro/paiements">Retour aux paiements</Link>
      <div className="entete">
        <h1>{nomClient ? `Paiements de ${nomClient}` : 'Journal des paiements'}</h1>
        <button type="button" onClick={exporter}>Exporter en CSV</button>
      </div>
      <Alerte>{erreurExport}</Alerte>

      <div className="filtres" role="search">
        <Champ label="Type" vide="Tous" options={TYPES_PAIEMENT} {...filtre('type')} />
        <Champ label="Numéro de reçu" type="search" placeholder="REC-…" {...filtre('numeroRecu')} />
        <Champ label="Payé à partir du" type="date" {...filtre('du')} />
        <Champ label="Payé jusqu'au" type="date" {...filtre('au')} />
        {cle && <button type="button" onClick={effacer}>{nomClient ? 'Voir tous les clients' : 'Effacer les filtres'}</button>}
      </div>

      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees && (donnees.content.length > 0
        ? (
          <TableauPaiements paiements={donnees.content} sansClient={Boolean(nomClient)}
            lienRecu={(p) => `/espace-pro/paiements/recus/${p.id}`} lienContrat={(p) => `/espace-pro/contrats/${p.contrat.id}`} />
        )
        : <p className="vide">{cle ? 'Aucun paiement ne correspond à ces critères.' : 'Aucun paiement reçu pour le moment.'}</p>)}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default JournalPaiements
