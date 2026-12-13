import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import ChampAgent from '../../../components/ChampAgent'
import SelecteurClient from '../../../components/SelecteurClient'
import { bienService } from '../../../services/bienService'
import { visiteService } from '../../../services/visiteService'
import { champDateHeure, DUREES_VISITE } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

// Planification directe d'une visite par l'agence (RG-V1 : seuls les biens disponibles sont proposés)
function VisiteFormulaire() {
  const naviguer = useNavigate()
  const [params] = useSearchParams()
  const { donnees: biens, erreur: erreurBiens } = useChargement(
    () => bienService.rechercher({ statut: 'DISPONIBLE', size: 100, sort: 'reference' }), [])
  const [clientId, setClientId] = useState('')
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  if (erreurBiens) return <Alerte>{erreurBiens.message}</Alerte>
  if (!biens) return <p>Chargement…</p>

  async function enregistrer(e) {
    e.preventDefault()
    const v = lireFormulaire(e.target)
    const visite = {
      ...v, bienId: Number(v.bienId), clientId: Number(clientId),
      agentId: v.agentId ? Number(v.agentId) : null, dureeMinutes: Number(v.dureeMinutes),
    }
    setEnvoi(true)
    setErreur(null)
    try {
      const planifiee = await visiteService.planifier(visite)
      naviguer(`/espace-pro/visites/${planifiee.id}`, { state: { message: 'La visite est planifiée.' } })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  const options = Object.fromEntries(biens.content.map((b) => [b.id, `${b.reference} · ${b.titre} (${b.ville})`]))

  return (
    <form onSubmit={enregistrer}>
      <Link to="/espace-pro/visites">Retour aux visites</Link>
      <h1>Planifier une visite</h1>

      <fieldset>
        <legend>Bien et client</legend>
        <Champ label="Bien (disponible)" name="bienId" required vide="Choisir un bien" options={options}
          defaultValue={params.get('bienId') ?? ''} erreur={erreur?.champs.bienId} />
        <SelecteurClient value={clientId} onChange={(e) => setClientId(e.target.value)} erreur={erreur?.champs.clientId} />
      </fieldset>

      <fieldset>
        <legend>Créneau</legend>
        <Champ label="Date et heure" name="dateHeure" type="datetime-local" required min={champDateHeure()} erreur={erreur?.champs.dateHeure} />
        <Champ label="Durée" name="dureeMinutes" options={DUREES_VISITE} defaultValue="45" erreur={erreur?.champs.dureeMinutes} />
        <ChampAgent erreur={erreur?.champs.agentId} />
      </fieldset>

      <Champ label="Commentaire (interne)" name="commentaire" lignes="3" maxLength="5000" large erreur={erreur?.champs.commentaire} />

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <button className="principal" disabled={envoi}>Planifier</button>
        <Link className="bouton" to="/espace-pro/visites">Annuler</Link>
      </div>
    </form>
  )
}

export default VisiteFormulaire
