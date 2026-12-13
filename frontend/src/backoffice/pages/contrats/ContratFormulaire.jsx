import { useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import SelecteurClient from '../../../components/SelecteurClient'
import { useAuth } from '../../../contexts/AuthContext'
import { bienService } from '../../../services/bienService'
import { contratService } from '../../../services/contratService'
import { MODES_PAIEMENT_VENTE, prix, TYPES_OFFRE } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

// Biens sur lesquels un contrat peut être établi : disponibles ou réservés (RG-B4)
async function biensContractualisables() {
  const [disponibles, reserves] = await Promise.all([
    bienService.rechercher({ statut: 'DISPONIBLE', size: 100 }),
    bienService.rechercher({ statut: 'RESERVE', size: 100 }),
  ])
  return [...disponibles.content, ...reserves.content]
}

// Réservé aux agents (voir AppRouter) : un contrat est toujours établi au nom de l'agent connecté
function ContratFormulaire() {
  const { id } = useParams()
  const { utilisateur } = useAuth()
  const { donnees, erreur } = useChargement(async () => {
    const [contrat, biens] = await Promise.all([id ? contratService.consulter(id) : {}, biensContractualisables()])
    return { contrat, biens }
  }, [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!donnees) return <p>Chargement…</p>
  if (donnees.contrat.statut && donnees.contrat.statut !== 'BROUILLON') {
    return <Alerte>Seul un contrat en brouillon peut être modifié.</Alerte>
  }
  if (donnees.contrat.agent && donnees.contrat.agent.id !== utilisateur.id) {
    return <Alerte>Seul l'agent qui a établi ce brouillon peut le modifier.</Alerte>
  }
  return <Formulaire contrat={donnees.contrat} biens={donnees.biens} />
}

function Formulaire({ contrat, biens }) {
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const [params] = useSearchParams()
  const [bienId, setBienId] = useState(String(contrat.bien?.id ?? params.get('bienId') ?? ''))
  const [clientId, setClientId] = useState(contrat.client?.id ?? '')
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  // Un contrat existant garde son type : seuls les biens du même type d'offre sont proposés
  const proposes = contrat.type ? biens.filter((b) => b.typeOffre === contrat.type) : biens
  const bien = proposes.find((b) => String(b.id) === bienId)
  const type = contrat.type ?? bien?.typeOffre

  const champ = (name, valeurParDefaut) => ({
    name, defaultValue: contrat[name] ?? valeurParDefaut ?? '', erreur: erreur?.champs[name],
  })

  async function enregistrer(e) {
    e.preventDefault()
    // L'agent n'est pas envoyé : le serveur attribue toujours le contrat à l'agent connecté
    const valeurs = { ...lireFormulaire(e.target), type, bienId: Number(bienId), clientId: Number(clientId) }
    setEnvoi(true)
    setErreur(null)
    try {
      const enregistre = contrat.id ? await contratService.modifier(contrat.id, valeurs) : await contratService.creer(valeurs)
      naviguer(`/espace-pro/contrats/${enregistre.id}`, { state: { message: 'Le contrat a été enregistré en brouillon.' } })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <h1>{contrat.id ? `Modifier ${contrat.numero}` : 'Établir un contrat'}</h1>

      <fieldset>
        <legend>Bien</legend>
        <Champ label="Bien" name="bienId" required large value={bienId} onChange={(e) => setBienId(e.target.value)}
          vide={proposes.length ? 'Choisir un bien disponible ou réservé' : 'Aucun bien disponible'}
          erreur={erreur?.champs.bienId}
          options={Object.fromEntries(proposes.map((b) => [b.id, `${b.reference} · ${b.titre} (${b.ville}) · ${TYPES_OFFRE[b.typeOffre]}`]))} />
        {bien && <p>Contrat de {type === 'VENTE' ? 'vente' : 'location'} · prix affiché : {prix(bien)} · propriétaire : {bien.proprietaire.nomComplet}</p>}
      </fieldset>

      <fieldset>
        <legend>Parties</legend>
        <SelecteurClient value={clientId} actuel={contrat.client} onChange={(e) => setClientId(e.target.value)}
          erreur={erreur?.champs.clientId} />
        <p>Agent : {utilisateur.prenom} {utilisateur.nom} (vous)</p>
      </fieldset>

      {type === 'VENTE' && (
        <fieldset key={`vente-${bienId}`}>
          <legend>Conditions de la vente</legend>
          <Champ label="Prix convenu (TND)" type="number" required min="0.001" step="0.001" {...champ('prixConvenu', bien?.prixVente)} />
          <Champ label="Mode de paiement" required vide="Choisir" options={MODES_PAIEMENT_VENTE} {...champ('modePaiement')} />
          <Champ label="Date de transfert de propriété" type="date" {...champ('dateTransfert')} />
        </fieldset>
      )}
      {type === 'LOCATION' && (
        <fieldset key={`location-${bienId}`}>
          <legend>Conditions de la location</legend>
          <Champ label="Loyer mensuel (TND)" type="number" required min="0.001" step="0.001" {...champ('loyerMensuel', bien?.loyerMensuel)} />
          <Champ label="Caution (TND)" type="number" min="0" step="0.001" {...champ('caution')} />
          <Champ label="Date de début" type="date" required {...champ('dateDebut')} />
          <Champ label="Date de fin" type="date" required {...champ('dateFin')} />
          <Champ label="Jour d'échéance (1 à 28)" type="number" required min="1" max="28" {...champ('jourEcheance', 5)} />
        </fieldset>
      )}

      <fieldset>
        <legend>Observations</legend>
        <Champ label="Observations" lignes="3" maxLength="5000" large {...champ('observations')} />
      </fieldset>

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <Link className="bouton" to={contrat.id ? `/espace-pro/contrats/${contrat.id}` : '/espace-pro/contrats'}>Annuler</Link>
        <button className="principal" disabled={envoi || !type}>Enregistrer le brouillon</button>
      </div>
    </form>
  )
}

export default ContratFormulaire
