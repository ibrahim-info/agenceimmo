import { useEffect, useRef, useState } from 'react'
import Icone from '../../components/Icone'
import { urlPhoto } from '../../services/api'

const deux = (n) => String(n).padStart(2, '0')

// Galerie d'un bien : grande photo, flèches, miniatures et affichage plein écran (Échap pour fermer, flèches du clavier)
function GaleriePhotos({ photos, titre }) {
  const [courante, setCourante] = useState(0)
  const [grand, setGrand] = useState(false)
  const dialogue = useRef(null)
  const total = photos.length

  const aller = (pas) => setCourante((i) => (i + pas + total) % total)

  useEffect(() => {
    const element = dialogue.current
    if (!element) return
    if (grand && !element.open) element.showModal()
    if (!grand && element.open) element.close()
  }, [grand])

  if (total === 0) {
    return <div className="ss-galerie ss-galerie-vide"><Icone nom="photos" taille={40} /><span>Photos à venir</span></div>
  }

  const clavier = (e) => {
    if (e.key === 'ArrowLeft') aller(-1)
    if (e.key === 'ArrowRight') aller(1)
  }
  const alt = (i) => `${titre}, photo ${i + 1} sur ${total}`

  return (
    <div className="ss-galerie">
      <div className="ss-galerie-principale" onKeyDown={clavier}>
        <button type="button" className="ss-galerie-image" onClick={() => setGrand(true)} aria-label="Agrandir la photo">
          <img src={urlPhoto(photos[courante])} alt={alt(courante)} />
        </button>
        {total > 1 && (
          <>
            <button type="button" className="ss-galerie-fleche ss-galerie-precedente" onClick={() => aller(-1)} aria-label="Photo précédente">
              <Icone nom="precedent" taille={22} />
            </button>
            <button type="button" className="ss-galerie-fleche ss-galerie-suivante" onClick={() => aller(1)} aria-label="Photo suivante">
              <Icone nom="suivant" taille={22} />
            </button>
          </>
        )}
        <span className="ss-galerie-compteur" aria-live="polite">{deux(courante + 1)} <small>/ {deux(total)}</small></span>
        <button type="button" className="ss-galerie-agrandir" onClick={() => setGrand(true)}>
          <Icone nom="agrandir" taille={14} /> {total} photo{total > 1 ? 's' : ''}
        </button>
      </div>

      {total > 1 && (
        <ul className="ss-galerie-miniatures">
          {photos.map((url, i) => (
            <li key={url}>
              <button type="button" onClick={() => setCourante(i)} aria-label={`Afficher la photo ${i + 1}`}
                aria-current={i === courante ? 'true' : undefined}>
                <img src={urlPhoto(url)} alt="" loading="lazy" />
              </button>
            </li>
          ))}
        </ul>
      )}

      <dialog ref={dialogue} className="ss-visionneuse" onClose={() => setGrand(false)} onKeyDown={clavier}
        aria-label={`Photos : ${titre}`}>
        <button type="button" className="ss-visionneuse-fermer" onClick={() => setGrand(false)} aria-label="Fermer">
          <Icone nom="fermer" taille={26} />
        </button>
        <img src={urlPhoto(photos[courante])} alt={alt(courante)} />
        {total > 1 && (
          <>
            <button type="button" className="ss-galerie-fleche ss-galerie-precedente" onClick={() => aller(-1)} aria-label="Photo précédente">
              <Icone nom="precedent" taille={28} />
            </button>
            <button type="button" className="ss-galerie-fleche ss-galerie-suivante" onClick={() => aller(1)} aria-label="Photo suivante">
              <Icone nom="suivant" taille={28} />
            </button>
          </>
        )}
        <span className="ss-visionneuse-compteur">{courante + 1} / {total}</span>
      </dialog>
    </div>
  )
}

export default GaleriePhotos
