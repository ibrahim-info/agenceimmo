import { Link } from 'react-router'
import { prix, surface, TYPES_BIEN, TYPES_OFFRE } from '../../utils/format'

function CartesBiens({ biens }) {
  return (
    <ul className="cartes">
      {biens.map((bien) => (
        <li key={bien.id}>
          <Link to={`/biens/${bien.id}`}>
            {bien.photos[0] ? <img src={bien.photos[0]} alt="" loading="lazy" /> : <span className="sans-photo">Photo à venir</span>}
            <strong>{bien.titre}</strong>
            <span className="prix">{prix(bien)}</span>
            <span>{TYPES_BIEN[bien.typeBien]}, {surface(bien.superficie)}, {bien.ville}</span>
            <small>{TYPES_OFFRE[bien.typeOffre]}</small>
          </Link>
        </li>
      ))}
    </ul>
  )
}

export default CartesBiens
