import { Link, useLocation } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import TableauVisites from '../../../components/TableauVisites'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { utilisateurService } from '../../../services/utilisateurService'
import { visiteService } from '../../../services/visiteService'
import { STATUTS_VISITE } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

// Les dates du filtre (jour entier) deviennent une période debut / fin pour l'API
function criteres({ du, au, ...autres }) {
  return { ...autres, debut: du ? `${du}T00:00:00` : null, fin: au ? `${au}T23:59:59` : null }
}

function VisitesListe() {
  const message = useLocation().state?.message
  const { utilisateur } = useAuth()
  // L'administrateur et la direction voient les visites de tous les agents
  const admin = utilisateur.role !== 'AGENT'
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur } = useChargement(() => visiteService.rechercher(criteres(filtres)), [cle])
  const { donnees: agenda } = useChargement(() => visiteService.agenda(), [])
  const { donnees: demandes } = useChargement(() => visiteService.rechercher({ statut: 'DEMANDEE', size: 1 }), [cle])
  const { donnees: agents } = useChargement(
    async () => (admin ? utilisateurService.rechercher({ role: 'AGENT', size: 100 }) : null), [admin])

  const optionsAgent = admin
    ? Object.fromEntries((agents?.content ?? []).map((a) => [a.id, `${a.prenom} ${a.nom}`]))
    : { [utilisateur.id]: 'Mes visites' }
  const filtre = (nom) => ({ value: filtres[nom] ?? '', onChange: (e) => modifier(nom, e.target.value) })
  const enAttente = demandes?.totalElements ?? 0

  return (
    <>
      <div className="entete">
        <h1>Visites</h1>
        {!lectureSeule(utilisateur) && <Link className="bouton principal" to="/espace-pro/visites/nouvelle">Planifier une visite</Link>}
      </div>
      <Alerte type="succes">{message}</Alerte>

      {enAttente > 0 && filtres.statut !== 'DEMANDEE' && (
        <p className="alerte alerte-info">
          {enAttente === 1 ? 'Une demande de visite attend' : `${enAttente} demandes de visite attendent`} une réponse.{' '}
          <button type="button" onClick={() => modifier('statut', 'DEMANDEE')}>Voir les demandes</button>
        </p>
      )}

      {agenda && (
        <section>
          <h2>{admin ? "Aujourd'hui à l'agence" : "Mon agenda aujourd'hui"}</h2>
          {agenda.aujourdhui.length > 0
            ? <TableauVisites visites={agenda.aujourdhui} />
            : <p className="vide">Aucune visite planifiée aujourd'hui.</p>}
          <p className="sous-titre">
            {agenda.semaine.length === 0 ? 'Aucune visite planifiée' : `${agenda.semaine.length} visite(s) planifiée(s)`} cette semaine.
          </p>
        </section>
      )}

      <h2>Toutes les visites</h2>
      <div className="filtres" role="search">
        <Champ label="Statut" vide="Tous" options={STATUTS_VISITE} {...filtre('statut')} />
        <Champ label="Agent" vide={admin ? 'Tous' : 'Mes visites et demandes'} options={optionsAgent} {...filtre('agentId')} />
        <Champ label="À partir du" type="date" {...filtre('du')} />
        <Champ label="Jusqu'au" type="date" {...filtre('au')} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>

      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees && (donnees.content.length > 0
        ? <TableauVisites visites={donnees.content} />
        : <p className="vide">{cle ? 'Aucune visite ne correspond à ces critères.' : 'Aucune visite pour le moment.'}</p>)}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default VisitesListe
