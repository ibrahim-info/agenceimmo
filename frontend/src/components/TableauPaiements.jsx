import { Link } from 'react-router'
import { date, montant, MODES_PAIEMENT_LOYER, objetPaiement } from '../utils/format'

// Journal des paiements reçus (loyers et ventes). « lienRecu » et « lienContrat » dépendent de l'espace.
function TableauPaiements({ paiements, lienRecu, lienContrat, sansClient }) {
  return (
    <table>
      <thead>
        <tr>
          <th>Reçu</th><th>Date</th><th>Objet</th><th>Bien</th>{!sansClient && <th>Client</th>}
          <th>Mode</th><th className="nombre">Montant</th>
        </tr>
      </thead>
      <tbody>
        {paiements.map((p) => (
          <tr key={p.id}>
            <td><Link to={lienRecu(p)}>{p.numeroRecu}</Link>{p.dateCorrection && <small>corrigé</small>}</td>
            <td data-label="Date">{date(p.datePaiement)}</td>
            <td data-label="Objet">
              {objetPaiement(p)}
              <small>Contrat {lienContrat ? <Link to={lienContrat(p)}>{p.contrat.numero}</Link> : p.contrat.numero}</small>
            </td>
            <td data-label="Bien">{p.contrat.bien.titre}<small>{p.contrat.bien.reference}</small></td>
            {!sansClient && <td data-label="Client">{p.contrat.client.nomComplet}</td>}
            <td data-label="Mode">{MODES_PAIEMENT_LOYER[p.modePaiement]}</td>
            <td data-label="Montant" className="nombre">{montant(p.montant)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default TableauPaiements
