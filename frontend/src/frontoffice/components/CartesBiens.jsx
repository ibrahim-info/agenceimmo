import { Fragment } from 'react'
import { Link } from 'react-router'
import Icone from '../../components/Icone'
import { urlPhoto } from '../../services/api'
import { EQUIPEMENTS, nombre, TYPES_BIEN } from '../../utils/format'

// Icône d'un équipement sur la carte
const ICONES_EQUIPEMENT = { PARKING: 'voiture', GARAGE: 'voiture', JARDIN: 'arbre' }

// Carte d'un bien : photo, badge de l'offre, prix, type, titre, ville, caractéristiques et équipements
export function CarteBien({ bien }) {
  const vente = bien.typeOffre === 'VENTE'
  const terrain = bien.typeBien === 'TERRAIN'
  const caracteristiques = [
    !terrain && bien.nombreChambres > 0 && { icone: 'lit', texte: bien.nombreChambres, titre: 'Chambres' },
    !terrain && bien.nombreSallesBain > 0 && { icone: 'bain', texte: bien.nombreSallesBain, titre: 'Salles de bain' },
    { icone: 'surface', texte: `${nombre(bien.superficie)} m²`, titre: 'Superficie' },
  ].filter(Boolean)
  const equipements = (bien.equipements ?? []).slice(0, 3)

  return (
    <Link to={`/biens/${bien.id}`} className="ss-carte">
      <div className="ss-carte-photo">
        {bien.photos[0]
          ? <img src={urlPhoto(bien.photos[0])} alt={bien.titre} loading="lazy" decoding="async" width="600" height="450" />
          : <span className="ss-carte-sans-photo">Photo à venir</span>}
        <span className={vente ? 'ss-badge ss-badge-vente' : 'ss-badge ss-badge-location'}>{vente ? 'À Vendre' : 'À Louer'}</span>
        <p className="ss-carte-prix">
          {nombre(vente ? bien.prixVente : bien.loyerMensuel)} TND
          {!vente && <span>/mois</span>}
        </p>
      </div>
      <div className="ss-carte-corps">
        <p className="ss-carte-type">{TYPES_BIEN[bien.typeBien]}</p>
        <h3>{bien.titre}</h3>
        <p className="ss-carte-lieu"><Icone nom="lieu" taille={14} /><span>{bien.ville}</span></p>
        <div className="ss-carte-ligne">
          {caracteristiques.map((c, i) => (
            <Fragment key={c.icone}>
              {i > 0 && <span className="ss-separateur" aria-hidden="true" />}
              <span title={c.titre}><Icone nom={c.icone} /><span className="visuellement-cache">{c.titre} : </span>{c.texte}</span>
            </Fragment>
          ))}
        </div>
        {equipements.length > 0 && (
          <div className="ss-carte-ligne ss-carte-equipements">
            {equipements.map((e) => <span key={e}><Icone nom={ICONES_EQUIPEMENT[e] ?? 'coche'} />{EQUIPEMENTS[e]}</span>)}
          </div>
        )}
      </div>
    </Link>
  )
}

function CartesBiens({ biens }) {
  return (
    <ul className="ss-grille">
      {biens.map((bien) => <li key={bien.id}><CarteBien bien={bien} /></li>)}
    </ul>
  )
}

export default CartesBiens
