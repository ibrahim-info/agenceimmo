import { useState } from 'react'
import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import { utilisateurService } from '../../services/utilisateurService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'

// Profil de l'utilisateur connecté (client, agent ou administrateur) : identité et mot de passe
function Profil() {
  const { donnees: profil, erreur: erreurChargement } = useChargement(utilisateurService.monProfil, [])
  const [erreur, setErreur] = useState(null)
  const [succes, setSucces] = useState(false)

  if (erreurChargement) return <Alerte>{erreurChargement.message}</Alerte>
  if (!profil) return <p>Chargement…</p>
  const champ = (name) => ({ name, defaultValue: profil[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    setSucces(false)
    setErreur(null)
    try {
      await utilisateurService.modifierMonProfil(lireFormulaire(e.target))
      setSucces(true)
    } catch (err) {
      setErreur(err)
    }
  }

  return (
    <>
      <form className="carte-formulaire" onSubmit={enregistrer}>
        <h1>Mon profil</h1>
        <Champ label="Prénom" required maxLength="255" {...champ('prenom')} />
        <Champ label="Nom" required maxLength="255" {...champ('nom')} />
        <Champ label="Email" type="email" required maxLength="255" {...champ('email')} />
        <Champ label="Téléphone" type="tel" maxLength="20" {...champ('telephone')} />
        {/* Le CIN ne concerne que les clients */}
        {profil.role === 'CLIENT' && <Champ label="CIN (8 chiffres)" required inputMode="numeric" pattern="\d{8}" maxLength="8" title="Exactement 8 chiffres" {...champ('cin')} />}
        <Alerte>{erreur?.message}</Alerte>
        <Alerte type="succes">{succes && 'Votre profil a été enregistré.'}</Alerte>
        <button className="principal">Enregistrer</button>
      </form>
      <MotDePasse />
    </>
  )
}

function MotDePasse() {
  const [erreur, setErreur] = useState(null)
  const [succes, setSucces] = useState(false)

  async function changer(e) {
    e.preventDefault()
    const formulaire = e.target
    const valeurs = lireFormulaire(formulaire)
    setSucces(false)
    if (valeurs.motDePasse !== valeurs.confirmation) {
      setErreur({ message: 'Données invalides', champs: { confirmation: 'Les deux mots de passe sont différents' } })
      return
    }
    setErreur(null)
    try {
      await utilisateurService.changerMonMotDePasse({ motDePasseActuel: valeurs.motDePasseActuel, motDePasse: valeurs.motDePasse })
      formulaire.reset()
      setSucces(true)
    } catch (err) {
      setErreur(err)
    }
  }

  return (
    <form className="carte-formulaire" onSubmit={changer}>
      <h2>Changer mon mot de passe</h2>
      <Champ label="Mot de passe actuel" type="password" name="motDePasseActuel" required autoComplete="current-password"
        erreur={erreur?.champs?.motDePasseActuel} />
      <Champ label="Nouveau mot de passe" type="password" name="motDePasse" required minLength="8" maxLength="72"
        autoComplete="new-password" erreur={erreur?.champs?.motDePasse} />
      <Champ label="Confirmation du nouveau mot de passe" type="password" name="confirmation" required minLength="8"
        maxLength="72" autoComplete="new-password" erreur={erreur?.champs?.confirmation} />
      <Alerte>{erreur?.message}</Alerte>
      <Alerte type="succes">{succes && 'Votre mot de passe a été changé. Vos autres sessions ont été fermées.'}</Alerte>
      <button className="principal">Changer le mot de passe</button>
    </form>
  )
}

export default Profil
