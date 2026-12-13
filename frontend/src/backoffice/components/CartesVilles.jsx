import { Link } from 'react-router'
import Icone from '../../components/Icone'

// Photos libres de droits (Wikimedia Commons), sources dans public/images/villes/SOURCES.md.
// Une ville sans photo garde une carte aux couleurs SweetSpace.
const PHOTOS = ['tunis', 'sfax', 'la-marsa', 'ariana', 'sousse', 'hammamet', 'nabeul', 'monastir', 'bizerte']

// « La Marsa » devient « la-marsa » ; accents retirés
const cle = (ville) => ville.normalize('NFD').replace(/[̀-ͯ]/g, '').trim().toLowerCase().replace(/\s+/g, '-')

export const photoVille = (ville) => (PHOTOS.includes(cle(ville)) ? `/images/villes/${cle(ville)}.jpg` : null)

/** Cartes des villes : photo en fond, nombre de biens, lien vers la liste des biens filtrée sur la ville. */
function CartesVilles({ villes }) {
  return (
    <ul className="villes">
      {villes.map(({ ville, total }) => {
        const photo = photoVille(ville)
        return (
          <li key={ville}>
            <Link to={`/espace-pro/biens?ville=${encodeURIComponent(ville)}`} className="ville">
              {photo
                ? <img src={photo} alt="" loading="lazy" />
                : <span className="ville-sans-photo" aria-hidden="true"><Icone nom="maison" taille={48} /></span>}
              <span className="ville-texte">
                <strong>{ville}</strong>
                <span>{total} bien{total > 1 ? 's' : ''}</span>
                <span className="ville-action">Voir les biens <Icone nom="fleche" taille={16} /></span>
              </span>
            </Link>
          </li>
        )
      })}
    </ul>
  )
}

export default CartesVilles
