import { Link, useLocation } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import TableauContrats from '../../../components/TableauContrats'
import { useAuth } from '../../../contexts/AuthContext'
import { contratService } from '../../../services/contratService'
import { utilisateurService } from '../../../services/utilisateurService'
import { STATUTS_CONTRAT, TYPES_OFFRE } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

function ContratsListe() {
  const message = useLocation().state?.message
  const { utilisateur } = useAuth()
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur } = useChargement(() => contratService.rechercher(filtres), [cle])
  // La liste des agents est réservée à l'administrateur ; un agent peut filtrer sur ses propres contrats
  // L'administrateur et la direction voient les contrats de tous les agents
  const admin = utilisateur.role !== 'AGENT'
  const { donnees: agents } = useChargement(
    async () => (admin ? utilisateurService.rechercher({ role: 'AGENT', size: 100 }) : null), [admin])

  const optionsAgent = admin
    ? Object.fromEntries((agents?.content ?? []).map((a) => [a.id, `${a.prenom} ${a.nom}`]))
    : { [utilisateur.id]: 'Mes contrats' }
  const filtre = (nom) => ({ value: filtres[nom] ?? '', onChange: (e) => modifier(nom, e.target.value) })

  return (
    <>
      <div className="entete">
        <h1>Contrats</h1>
        {!admin && <Link className="bouton principal" to="/espace-pro/contrats/nouveau">Établir un contrat</Link>}
      </div>
      <Alerte type="succes">{message}</Alerte>

      <div className="filtres" role="search">
        <Champ label="Numéro" type="search" placeholder="CTR-…" {...filtre('numero')} />
        <Champ label="Type" vide="Tous" options={TYPES_OFFRE} {...filtre('type')} />
        <Champ label="Statut" vide="Tous" options={STATUTS_CONTRAT} {...filtre('statut')} />
        <Champ label="Agent" vide="Tous" options={optionsAgent} {...filtre('agentId')} />
        <Champ label="Signé à partir du" type="date" {...filtre('du')} />
        <Champ label="Signé jusqu'au" type="date" {...filtre('au')} />
        <Champ label="Échéance" vide="Toutes" options={{ true: 'Bail finissant sous 30 jours' }} {...filtre('finProche')} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>

      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees && (donnees.content.length > 0
        ? <TableauContrats contrats={donnees.content} />
        : <p className="vide">{cle ? 'Aucun contrat ne correspond à ces critères.' : 'Aucun contrat pour le moment.'}</p>)}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default ContratsListe
