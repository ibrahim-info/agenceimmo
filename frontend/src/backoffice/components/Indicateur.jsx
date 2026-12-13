import { Link } from 'react-router'
import Icone from '../../components/Icone'

/** Carte d'indicateur : icône, valeur, intitulé et précision facultative ; cliquable si « lien » est donné (« #… » : ancre dans la page). */
function Indicateur({ icone, valeur, unite, libelle, detail, lien }) {
  const contenu = (
    <>
      <span className="indicateur-icone"><Icone nom={icone} taille={22} /></span>
      <span className="indicateur-valeur">{valeur}{unite && <small> {unite}</small>}</span>
      <span className="indicateur-libelle">{libelle}</span>
      {detail && <small>{detail}</small>}
    </>
  )
  return (
    <li>
      {lien?.startsWith('#') && <a href={lien} className="indicateur">{contenu}</a>}
      {lien && !lien.startsWith('#') && <Link to={lien} className="indicateur">{contenu}</Link>}
      {!lien && <div className="indicateur">{contenu}</div>}
    </li>
  )
}

export default Indicateur
