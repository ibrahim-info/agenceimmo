import { useEffect, useRef } from 'react'
import { Link } from 'react-router'
import Icone from '../../components/Icone'

// Message de confirmation par-dessus la page, façon « toast » : se ferme avec OK, Échap
// ou un clic n'importe où ; un lien secondaire permet d'aller plus loin.
function MessageConfirmation({ titre, texte, lien, libelleLien, onFermer }) {
  const boutonOk = useRef(null)

  useEffect(() => {
    boutonOk.current?.focus()
    const echap = (e) => e.key === 'Escape' && onFermer()
    document.addEventListener('keydown', echap)
    return () => document.removeEventListener('keydown', echap)
  }, [onFermer])

  return (
    <div className="ss-toast-fond" onClick={onFermer}>
      <div className="ss-toast" role="alertdialog" aria-modal="true" aria-labelledby="ss-toast-titre" aria-describedby="ss-toast-texte">
        <span className="ss-toast-icone"><Icone nom="coche" taille={26} /></span>
        <p id="ss-toast-titre" className="ss-toast-titre">{titre}</p>
        {texte && <p id="ss-toast-texte" className="ss-toast-texte">{texte}</p>}
        <div className="ss-toast-boutons">
          {lien && <Link to={lien} className="ss-bouton ss-bouton-clair">{libelleLien}</Link>}
          <button ref={boutonOk} type="button" className="ss-bouton ss-bouton-accent">OK</button>
        </div>
      </div>
    </div>
  )
}

export default MessageConfirmation
