import { useState } from 'react'
import { useAuth } from '../contexts/AuthContext'

// « className » permet de reprendre le style de l'endroit où le bouton est placé
function BoutonDeconnexion({ className = 'deconnexion', children = 'Se déconnecter' }) {
  const { deconnecter } = useAuth()
  const [echec, setEchec] = useState(false)
  return (
    <button type="button" className={className} onClick={() => deconnecter().catch(() => setEchec(true))}>
      {echec ? 'Échec, réessayer' : children}
    </button>
  )
}

export default BoutonDeconnexion
