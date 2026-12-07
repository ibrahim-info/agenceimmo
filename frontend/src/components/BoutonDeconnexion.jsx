import { useState } from 'react'
import { useAuth } from '../contexts/AuthContext'

function BoutonDeconnexion() {
  const { deconnecter } = useAuth()
  const [echec, setEchec] = useState(false)
  return (
    <button type="button" className="deconnexion" onClick={() => deconnecter().catch(() => setEchec(true))}>
      {echec ? 'Échec, réessayer' : 'Se déconnecter'}
    </button>
  )
}

export default BoutonDeconnexion
