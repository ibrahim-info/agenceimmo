import { useState } from 'react'
import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import { utilisateurService } from '../../services/utilisateurService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'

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
    <form className="carte-formulaire" onSubmit={enregistrer}>
      <h1>Mon profil</h1>
      <Champ label="Prénom" required maxLength="255" {...champ('prenom')} />
      <Champ label="Nom" required maxLength="255" {...champ('nom')} />
      <Champ label="Email" type="email" required maxLength="255" {...champ('email')} />
      <Champ label="Téléphone" type="tel" maxLength="20" {...champ('telephone')} />
      <Alerte>{erreur?.message}</Alerte>
      <Alerte type="succes">{succes && 'Votre profil a été enregistré.'}</Alerte>
      <button className="principal">Enregistrer</button>
    </form>
  )
}

export default Profil
