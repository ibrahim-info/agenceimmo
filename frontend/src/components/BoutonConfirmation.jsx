import { useRef } from 'react'

// Bouton qui demande une confirmation avant d'exécuter l'action.
function BoutonConfirmation({ question, onConfirm, className, disabled, children }) {
  const dialogue = useRef(null)
  return (
    <>
      <button type="button" className={className} disabled={disabled} onClick={() => dialogue.current.showModal()}>
        {children}
      </button>
      <dialog ref={dialogue}>
        <p>{question}</p>
        <div className="actions">
          <button type="button" onClick={() => dialogue.current.close()}>Annuler</button>
          <button type="button" className="danger" onClick={() => { dialogue.current.close(); onConfirm() }}>
            {children}
          </button>
        </div>
      </dialog>
    </>
  )
}

export default BoutonConfirmation
