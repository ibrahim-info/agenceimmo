import { Link } from 'react-router'
import BadgeContrat from './BadgeContrat'
import { date, montantContrat, TYPES_OFFRE } from '../utils/format'

// « lien » donne l'adresse du détail d'un contrat (back-office ou espace client)
function TableauContrats({ contrats, lien = (contrat) => `/espace-pro/contrats/${contrat.id}`, sansClient }) {
  return (
    <table>
      <thead>
        <tr>
          <th>Contrat</th><th>Bien</th>{!sansClient && <th>Client</th>}<th>Signature</th>
          <th className="nombre">Montant</th><th>Statut</th>
        </tr>
      </thead>
      <tbody>
        {contrats.map((contrat) => (
          <tr key={contrat.id}>
            <td>
              <Link to={lien(contrat)}>{contrat.numero}</Link>
              <small>{TYPES_OFFRE[contrat.type]}</small>
            </td>
            <td data-label="Bien">{contrat.bien.titre}<small>{contrat.bien.reference} · {contrat.bien.ville}</small></td>
            {!sansClient && <td data-label="Client">{contrat.client.nomComplet}<small>Agent : {contrat.agent.nomComplet}</small></td>}
            <td data-label="Signature">{contrat.dateSignature ? date(contrat.dateSignature) : '-'}</td>
            <td data-label="Montant" className="nombre">{montantContrat(contrat)}</td>
            <td data-label="Statut"><BadgeContrat statut={contrat.statut} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default TableauContrats
