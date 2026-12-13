import { useState } from 'react'
import { Link, Navigate } from 'react-router'
import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import { accueil, useAuth } from '../../contexts/AuthContext'
import { authService } from '../../services/authService'
import { lireFormulaire } from '../../utils/formulaire'

function Register() {
  const { utilisateur, connecter } = useAuth()
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const champ = (name) => ({ name, erreur: erreur?.champs[name] })

  if (utilisateur) return <Navigate to={accueil(utilisateur.role)} replace />

  async function envoyer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    setEnvoi(true)
    setErreur(null)
    try {
      await authService.inscrire(valeurs)
      await connecter('client', { email: valeurs.email, motDePasse: valeurs.motDePasse })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form className="carte-formulaire" onSubmit={envoyer}>
      <h1>Créer un compte</h1>
      <Champ label="Prénom" required maxLength="255" autoComplete="given-name" {...champ('prenom')} />
      <Champ label="Nom" required maxLength="255" autoComplete="family-name" {...champ('nom')} />
      <Champ label="Email" type="email" required maxLength="255" autoComplete="username" {...champ('email')} />
      <Champ label="Téléphone" type="tel" maxLength="20" autoComplete="tel" {...champ('telephone')} />
      <Champ label="CIN (8 chiffres)" required inputMode="numeric" pattern="\d{8}" maxLength="8" title="Exactement 8 chiffres" {...champ('cin')} />
      <Champ label="Mot de passe (8 caractères minimum)" type="password" required minLength="8" maxLength="72"
        autoComplete="new-password" {...champ('motDePasse')} />
      <Alerte>{erreur?.message}</Alerte>
      <button className="principal" disabled={envoi}>Créer mon compte</button>
      <p>Déjà inscrit ? <Link to="/connexion">Se connecter</Link></p>
    </form>
  )
}

export default Register
