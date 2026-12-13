import { Link } from 'react-router'
import BadgeEcheance from './BadgeEcheance'
import { date, montant, moisAnnee } from '../utils/format'

// Échéances de plusieurs contrats (impayés, prochaines échéances), avec leur locataire et leur bien
function TableauEcheances({ echeances }) {
  return (
    <table>
      <thead>
        <tr>
          <th>Échéance</th><th>Locataire</th><th>Bien</th><th className="nombre">Dû</th>
          <th className="nombre">Reste</th><th>Statut</th>
        </tr>
      </thead>
      <tbody>
        {echeances.map((e) => (
          <tr key={e.id}>
            <td>
              {date(e.dateEcheance)}
              <small>{moisAnnee(e.mois, e.annee)} · <Link to={`/espace-pro/contrats/${e.contrat.id}`}>{e.contrat.numero}</Link></small>
            </td>
            <td data-label="Locataire">{e.contrat.client.nomComplet}<small>{e.contrat.client.telephone ?? e.contrat.client.email}</small></td>
            <td data-label="Bien">{e.contrat.bien.titre}<small>{e.contrat.bien.reference}</small></td>
            <td data-label="Dû" className="nombre">{montant(e.montantDu)}</td>
            <td data-label="Reste" className="nombre">{montant(e.resteAPayer)}</td>
            <td data-label="Statut"><BadgeEcheance echeance={e} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default TableauEcheances
