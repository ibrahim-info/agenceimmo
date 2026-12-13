import { Link } from 'react-router'
import BadgeVisite from './BadgeVisite'
import { dateHeure, heure } from '../utils/format'

// « lien » donne l'adresse du détail d'une visite (back-office ou espace client), ou null si elle n'est pas consultable ;
// « sansClient » masque la colonne client (espace client, ou fiche d'un client)
function TableauVisites({ visites, lien = (visite) => `/espace-pro/visites/${visite.id}`, sansClient }) {
  return (
    <table>
      <thead>
        <tr>
          <th>Créneau</th><th>Bien</th>{!sansClient && <th>Client</th>}<th>Agent</th><th>Statut</th>
        </tr>
      </thead>
      <tbody>
        {visites.map((visite) => (
          <tr key={visite.id}>
            <td>
              {lien(visite) ? <Link to={lien(visite)}>{dateHeure(visite.dateHeure)}</Link> : dateHeure(visite.dateHeure)}
              <small>jusqu'à {heure(visite.dateHeureFin)}{visite.statut === 'DEMANDEE' && ' (souhaité)'}</small>
            </td>
            <td data-label="Bien">{visite.bien.titre}<small>{visite.bien.reference} · {visite.bien.ville}</small></td>
            {!sansClient && <td data-label="Client">{visite.client.nomComplet}<small>{visite.client.telephone ?? visite.client.email}</small></td>}
            <td data-label="Agent">{visite.agent?.nomComplet ?? <span className="discret">À désigner</span>}</td>
            <td data-label="Statut"><BadgeVisite statut={visite.statut} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default TableauVisites
