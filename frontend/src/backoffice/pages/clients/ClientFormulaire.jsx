import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import { utilisateurService } from '../../../services/utilisateurService'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function ClientFormulaire() {
  const { id } = useParams()
  const { donnees, erreur } = useChargement(async () => (id ? utilisateurService.client(id) : {}), [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!donnees) return <p>Chargement…</p>
  return <Formulaire client={donnees} />
}

function Formulaire({ client }) {
  const naviguer = useNavigate()
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const champ = (name) => ({ name, defaultValue: client[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    setEnvoi(true)
    setErreur(null)
    try {
      const enregistre = client.id
        ? await utilisateurService.modifierClient(client.id, valeurs)
        : await utilisateurService.creerClient(valeurs)
      naviguer(`/espace-pro/clients/${enregistre.id}`, { state: { message: 'Le client a été enregistré.' } })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <h1>{client.id ? `Modifier ${client.prenom} ${client.nom}` : 'Ajouter un client'}</h1>

      <fieldset>
        <legend>Identité</legend>
        <Champ label="Prénom" required maxLength="255" {...champ('prenom')} />
        <Champ label="Nom" required maxLength="255" {...champ('nom')} />
        <Champ label="CIN (8 chiffres)" required inputMode="numeric" pattern="\d{8}" maxLength="8"
          title="Exactement 8 chiffres" {...champ('cin')} />
      </fieldset>

      <fieldset>
        <legend>Coordonnées et connexion</legend>
        <Champ label="Email" type="email" required maxLength="255" {...champ('email')} />
        <Champ label="Téléphone" type="tel" maxLength="20" {...champ('telephone')} />
        {/* Saisi seulement à la création : le client le change ensuite depuis son profil */}
        {!client.id && (
          <Champ label="Mot de passe initial, à communiquer au client (8 caractères minimum)" type="password" required
            minLength="8" maxLength="72" autoComplete="new-password" large {...champ('motDePasse')} />
        )}
      </fieldset>

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <Link className="bouton" to={client.id ? `/espace-pro/clients/${client.id}` : '/espace-pro/clients'}>Annuler</Link>
        <button className="principal" disabled={envoi}>Enregistrer</button>
      </div>
    </form>
  )
}

export default ClientFormulaire
