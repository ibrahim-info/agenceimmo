import { useState } from 'react'
import { Navigate } from 'react-router'
import Alerte from './Alerte'
import Champ from './Champ'
import { accueil, useAuth } from '../contexts/AuthContext'
import { lireFormulaire } from '../utils/formulaire'

// Formulaire commun aux deux espaces (« client » ou « pro »).
function ConnexionFormulaire({ espace, titre, children }) {
  const { utilisateur, connecter } = useAuth()
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  if (utilisateur) return <Navigate to={accueil(utilisateur.role)} replace />

  async function envoyer(e) {
    e.preventDefault()
    setEnvoi(true)
    setErreur(null)
    try {
      await connecter(espace, lireFormulaire(e.target))
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form className="carte-formulaire" onSubmit={envoyer}>
      <h1>{titre}</h1>
      <Champ label="Email" name="email" type="email" required autoComplete="username" />
      <Champ label="Mot de passe" name="motDePasse" type="password" required autoComplete="current-password" />
      <Alerte>{erreur?.message}</Alerte>
      <button className="principal" disabled={envoi}>Se connecter</button>
      {children}
    </form>
  )
}

export default ConnexionFormulaire
