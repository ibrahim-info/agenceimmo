import { Link, useParams } from 'react-router'
import Alerte from '../../components/Alerte'
import { catalogueService } from '../../services/catalogueService'
import { date, prix, surface, TYPES_BIEN, TYPES_OFFRE } from '../../utils/format'
import { useChargement } from '../../utils/useChargement'

function BienDetails() {
  const { id } = useParams()
  const { donnees: bien, erreur } = useChargement(() => catalogueService.consulter(id), [id])

  if (erreur) return <><Alerte>{erreur.message}</Alerte><Link to="/biens">Voir les biens disponibles</Link></>
  if (!bien) return <p>Chargement…</p>

  return (
    <>
      <Link to="/biens">Retour aux biens</Link>
      <div className="entete">
        <div>
          <h1>{bien.titre}</h1>
          <p className="sous-titre">{[bien.codePostal, bien.ville].filter(Boolean).join(' ')}, référence {bien.reference}</p>
        </div>
        <p className="prix">{prix(bien)}</p>
      </div>
      {bien.photos.length > 0 && (
        <ul className="photos">
          {bien.photos.map((url, i) => (
            <li key={url}><a href={url} target="_blank" rel="noreferrer"><img src={url} alt={`Photo ${i + 1} du bien`} /></a></li>
          ))}
        </ul>
      )}
      <section>
        <h2>Caractéristiques</h2>
        <dl className="details">
          <div><dt>Type</dt><dd>{TYPES_BIEN[bien.typeBien]}</dd></div>
          <div><dt>Offre</dt><dd>{TYPES_OFFRE[bien.typeOffre]}</dd></div>
          <div><dt>Superficie</dt><dd>{surface(bien.superficie)}</dd></div>
          {bien.nombrePieces !== null && <div><dt>Pièces</dt><dd>{bien.nombrePieces}</dd></div>}
          {bien.nombreChambres !== null && <div><dt>Chambres</dt><dd>{bien.nombreChambres}</dd></div>}
          {bien.etage !== null && <div><dt>Étage</dt><dd>{bien.etage}</dd></div>}
          <div><dt>En ligne depuis le</dt><dd>{date(bien.dateMiseEnLigne)}</dd></div>
        </dl>
        {bien.description && <p className="description">{bien.description}</p>}
      </section>
    </>
  )
}

export default BienDetails
