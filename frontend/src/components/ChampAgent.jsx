import Champ from './Champ'
import { useAuth } from '../contexts/AuthContext'
import { utilisateurService } from '../services/utilisateurService'
import { useChargement } from '../utils/useChargement'

// Agent qui accompagnera une visite. Un agent est toujours désigné lui-même (le serveur l'impose) ;
// un administrateur choisit parmi les agents actifs.
function ChampAgent({ defaultValue, erreur }) {
  const { utilisateur } = useAuth()
  const admin = utilisateur.role === 'ADMIN'
  const { donnees, erreur: erreurChargement } = useChargement(
    async () => (admin ? utilisateurService.rechercher({ role: 'AGENT', size: 100 }) : null), [admin])

  if (!admin) {
    return <p className="champ">Agent : {utilisateur.prenom} {utilisateur.nom} (vous)</p>
  }
  const agents = (donnees?.content ?? []).filter((a) => a.actif)
  return (
    <Champ label="Agent" name="agentId" required vide="Choisir un agent" defaultValue={defaultValue ?? ''}
      key={agents.length} // la valeur par défaut s'applique une fois la liste chargée
      erreur={erreur ?? erreurChargement?.message}
      options={Object.fromEntries(agents.map((a) => [a.id, `${a.prenom} ${a.nom}`]))} />
  )
}

export default ChampAgent
