import { Link } from 'react-router'
import BadgeStatut from './BadgeStatut'
import { prix, surface, TYPES_BIEN, TYPES_OFFRE } from '../utils/format'

function TableauBiens({ biens }) {
  return (
    <table>
      <thead>
        <tr><th>Bien</th><th>Type</th><th>Ville</th><th className="nombre">Surface</th><th className="nombre">Prix</th><th>Statut</th></tr>
      </thead>
      <tbody>
        {biens.map((bien) => (
          <tr key={bien.id}>
            <td>
              <Link to={`/espace-pro/biens/${bien.id}`}>{bien.titre}</Link>
              <small>{bien.reference}</small>
            </td>
            <td data-label="Type">{TYPES_BIEN[bien.typeBien]}<small>{TYPES_OFFRE[bien.typeOffre]}</small></td>
            <td data-label="Ville">{bien.ville}</td>
            <td data-label="Surface" className="nombre">{surface(bien.superficie)}</td>
            <td data-label="Prix" className="nombre">{prix(bien)}</td>
            <td data-label="Statut"><BadgeStatut statut={bien.statut} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default TableauBiens
