import { createContext, useContext, useEffect, useState } from 'react'
import { surSessionPerdue } from '../services/api'
import { authService } from '../services/authService'

const AuthContext = createContext(null)

export const useAuth = () => useContext(AuthContext)

// Page d'accueil de chaque rôle après la connexion
export const accueil = (role) => (role === 'CLIENT' ? '/mon-espace' : '/espace-pro/dashboard')

export function AuthProvider({ children }) {
  // undefined : vérification en cours, null : visiteur
  const [utilisateur, setUtilisateur] = useState(undefined)

  useEffect(() => {
    surSessionPerdue(() => setUtilisateur(null))
    authService.moi().then(setUtilisateur, () => setUtilisateur(null))
  }, [])

  async function connecter(espace, identifiants) {
    setUtilisateur(await authService.connecter(espace, identifiants))
  }

  async function deconnecter() {
    await authService.deconnecter()
    setUtilisateur(null)
  }

  return <AuthContext value={{ utilisateur, connecter, deconnecter }}>{children}</AuthContext>
}
