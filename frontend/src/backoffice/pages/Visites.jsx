import { useState } from 'react'
import Alerte from '../../components/Alerte'
import BoutonConfirmation from '../../components/BoutonConfirmation'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { useAuth } from '../../contexts/AuthContext'
import { bienService } from '../../services/bienService'
import { utilisateurService } from '../../services/utilisateurService'
import { visiteService } from '../../services/visiteService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

const STATUTS_VISITE = {
  PLANIFIEE: 'Planifiée',
  EFFECTUEE: 'Effectuée',
  ANNULEE: 'Annulée',
}

const dateHeure = (valeur) => valeur ? new Date(valeur).toLocaleString('fr-FR') : '—'

function Visites() {
  const { utilisateur } = useAuth()
  const estAdmin = utilisateur.role === 'ADMIN'
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(
    () => visiteService.rechercher({ ...filtres, size: 12 }),
    [cle],
  )
  const { donnees: agenda, recharger: rechargerAgenda } = useChargement(visiteService.agenda, [])
  const { donnees: references, erreur: erreurReferences } = useChargement(
    async () => {
      if (!estAdmin) return null
      const [biens, clients, agents] = await Promise.all([
        bienService.rechercher({ page: 0, size: 100, statut: 'DISPONIBLE' }),
        utilisateurService.rechercher({ page: 0, size: 100, role: 'CLIENT' }),
        utilisateurService.rechercher({ page: 0, size: 100, role: 'AGENT' }),
      ])
      return {
        biens: biens.content,
        clients: clients.content.filter((client) => client.actif),
        agents: agents.content.filter((agent) => agent.actif),
      }
    },
    [estAdmin],
  )
  const [action, setAction] = useState(null)
  const [planification, setPlanification] = useState(false)
  const [message, setMessage] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  async function effectuer(visitId, type, valeurs) {
    setEnvoi(true)
    setMessage(null)
    try {
      if (type === 'cloture') {
        await visiteService.cloturer(visitId, {
          interesse: valeurs.interesse === 'true',
          commentaire: valeurs.commentaire,
        })
      } else if (type === 'annulation') {
        await visiteService.annuler(visitId, valeurs.motif)
      } else if (type === 'reprogrammer') {
        await visiteService.reprogrammer(visitId, valeurs)
      } else {
        await visiteService.modifierCommentaire(visitId, valeurs.commentaire)
      }
      setAction(null)
      setMessage({ type: 'succes', texte: 'La visite a été mise à jour.' })
      recharger()
      rechargerAgenda()
    } finally {
      setEnvoi(false)
    }
  }

  async function planifier(valeurs) {
    setEnvoi(true)
    setMessage(null)
    try {
      await visiteService.planifier({
        ...valeurs,
        bienId: Number(valeurs.bienId),
        clientId: Number(valeurs.clientId),
        agentId: Number(valeurs.agentId),
      })
      setPlanification(false)
      setMessage({ type: 'succes', texte: 'La visite a été planifiée.' })
      recharger()
      rechargerAgenda()
    } finally {
      setEnvoi(false)
    }
  }

  async function supprimer(visite) {
    setMessage(null)
    try {
      await visiteService.supprimer(visite.id)
      setMessage({ type: 'succes', texte: 'La visite planifiée a été supprimée.' })
      recharger()
      rechargerAgenda()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  return (
    <>
      <div className="entete">
        <h1>Visites</h1>
        {estAdmin && (
          <button type="button" className="principal" onClick={() => setPlanification((ouverte) => !ouverte)}>
            {planification ? 'Fermer' : 'Planifier une visite'}
          </button>
        )}
      </div>
      <Alerte type={message?.type}>{message?.texte}</Alerte>
      {planification && (
        <FormulairePlanification
          references={references}
          erreurReferences={erreurReferences}
          onAnnuler={() => setPlanification(false)}
          onSoumettre={planifier}
          envoi={envoi}
        />
      )}

      {agenda && (
        <section>
          <h2>Agenda</h2>
          <div className="details">
            <div>
              <h3>Aujourd’hui</h3>
              <ListeAgenda visites={agenda.aujourdhui} />
            </div>
            <div>
              <h3>Cette semaine</h3>
              <ListeAgenda visites={agenda.semaine} />
            </div>
          </div>
        </section>
      )}

      <h2>Historique et visites planifiées</h2>
      <div className="filtres" role="search">
        <Champ
          label="Statut"
          vide="Tous"
          options={STATUTS_VISITE}
          value={filtres.statut ?? ''}
          onChange={(e) => modifier('statut', e.target.value)}
        />
        <Champ
          label="À partir du"
          type="datetime-local"
          value={filtres.debut ?? ''}
          onChange={(e) => modifier('debut', e.target.value)}
        />
        <Champ
          label="Jusqu’au"
          type="datetime-local"
          value={filtres.fin ?? ''}
          onChange={(e) => modifier('fin', e.target.value)}
        />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement des visites…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucune visite ne correspond à ces critères.</p>}
      {donnees?.content.length > 0 && (
        <>
          <div className="tableau-defilant">
            <table>
              <thead>
                <tr>
                  <th>Date</th><th>Bien</th><th>Client</th><th>Agent</th><th>Durée</th><th>Statut</th><th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {donnees.content.map((visite) => (
                  <tr key={visite.id}>
                    <td data-label="Date">{dateHeure(visite.dateHeure)}</td>
                    <td data-label="Bien">{visite.bien.titre}<small>{visite.bien.reference}</small></td>
                    <td data-label="Client">{visite.client.nomComplet}</td>
                    <td data-label="Agent">{visite.agent.nomComplet}</td>
                    <td data-label="Durée">{visite.dureeMinutes} min</td>
                    <td data-label="Statut">
                      <span className="badge">{STATUTS_VISITE[visite.statut] ?? visite.statut}</span>
                      {visite.motifAnnulation && <small>{visite.motifAnnulation}</small>}
                    </td>
                    <td>
                      <ActionsVisite
                        visite={visite}
                        action={action?.visite.id === visite.id ? action.type : null}
                        onChoisir={(type) => setAction({ type, visite })}
                        onAnnuler={() => setAction(null)}
                        onSoumettre={(type, valeurs) => effectuer(visite.id, type, valeurs)}
                        onSupprimer={() => supprimer(visite)}
                        envoi={envoi}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />
        </>
      )}
    </>
  )
}

function ListeAgenda({ visites }) {
  if (!visites?.length) return <p className="vide">Aucune visite planifiée.</p>
  return (
    <ul>
      {visites.map((visite) => (
        <li key={visite.id}>
          {dateHeure(visite.dateHeure)} — {visite.bien.titre}, {visite.client.nomComplet}
        </li>
      ))}
    </ul>
  )
}

function ActionsVisite({ visite, action, onChoisir, onAnnuler, onSoumettre, onSupprimer, envoi }) {
  if (action) {
    return (
      <FormulaireAction
        key={`${visite.id}-${action}`}
        type={action}
        visite={visite}
        onAnnuler={onAnnuler}
        onSoumettre={(valeurs) => onSoumettre(action, valeurs)}
        envoi={envoi}
      />
    )
  }

  return (
    <div className="actions">
      {visite.statut === 'PLANIFIEE' && (
        <>
          <button type="button" onClick={() => onChoisir('reprogrammer')}>Reprogrammer</button>
          <button type="button" onClick={() => onChoisir('cloture')}>Clôturer</button>
          <button type="button" onClick={() => onChoisir('annulation')}>Annuler la visite</button>
          <BoutonConfirmation
            question="Supprimer cette visite planifiée ? Cette action est définitive."
            onConfirm={onSupprimer}
          >
            Supprimer
          </BoutonConfirmation>
        </>
      )}
      <button type="button" onClick={() => onChoisir('commentaire')}>Commentaire</button>
    </div>
  )
}

function FormulaireAction({ type, visite, onAnnuler, onSoumettre, envoi }) {
  const [erreur, setErreur] = useState(null)

  async function soumettre(e) {
    e.preventDefault()
    try {
      const valeurs = lireFormulaire(e.target)
      if (type === 'reprogrammer') {
        valeurs.bienId = visite.bien.id
        valeurs.clientId = visite.client.id
        valeurs.agentId = visite.agent.id
      }
      await onSoumettre(valeurs)
      setErreur(null)
    } catch (err) {
      setErreur(err.message)
    }
  }

  return (
    <form onSubmit={soumettre}>
      {type === 'cloture' && (
        <Champ
          label="Client intéressé ?"
          name="interesse"
          required
          options={{ true: 'Oui', false: 'Non' }}
          vide="Choisir"
        />
      )}
      {type === 'annulation' && (
        <Champ label="Motif d’annulation" name="motif" required maxLength="255" />
      )}
      {type === 'reprogrammer' && (
        <>
          <Champ
            label="Date et heure"
            name="dateHeure"
            type="datetime-local"
            required
            defaultValue={visite.dateHeure.slice(0, 16)}
          />
          <Champ
            label="Durée (minutes)"
            name="dureeMinutes"
            type="number"
            min="15"
            max="180"
            required
            defaultValue={visite.dureeMinutes}
          />
        </>
      )}
      {type !== 'annulation' && (
        <Champ
          label="Commentaire"
          name="commentaire"
          lignes={3}
          maxLength="5000"
          defaultValue={visite.commentaire ?? ''}
        />
      )}
      <Alerte>{erreur}</Alerte>
      <div className="actions">
        <button type="button" onClick={onAnnuler}>Retour</button>
        <button className="principal" disabled={envoi}>Enregistrer</button>
      </div>
    </form>
  )
}

function FormulairePlanification({ references, erreurReferences, onAnnuler, onSoumettre, envoi }) {
  const [erreur, setErreur] = useState(null)

  async function soumettre(e) {
    e.preventDefault()
    try {
      await onSoumettre(lireFormulaire(e.target))
      setErreur(null)
    } catch (err) {
      setErreur(err.message)
    }
  }

  const biens = Object.fromEntries((references?.biens ?? []).map((bien) => [
    bien.id,
    `${bien.reference} — ${bien.titre}`,
  ]))
  const clients = Object.fromEntries((references?.clients ?? []).map((client) => [
    client.id,
    `${client.prenom} ${client.nom} (${client.email})`,
  ]))
  const agents = Object.fromEntries((references?.agents ?? []).map((agent) => [
    agent.id,
    `${agent.prenom} ${agent.nom}`,
  ]))

  return (
    <form onSubmit={soumettre}>
      <fieldset>
        <legend>Planifier une visite</legend>
        <Alerte>{erreurReferences?.message}</Alerte>
        {!references && !erreurReferences && <p>Chargement des biens, clients et agents…</p>}
        <Champ label="Bien disponible" name="bienId" required vide="Sélectionner" options={biens} />
        <Champ label="Client" name="clientId" required vide="Sélectionner" options={clients} />
        <Champ label="Agent" name="agentId" required vide="Sélectionner" options={agents} />
        <Champ label="Date et heure" name="dateHeure" type="datetime-local" required />
        <Champ label="Durée (minutes)" name="dureeMinutes" type="number" min="15" max="180" defaultValue="45" />
        <Champ label="Commentaire" name="commentaire" lignes={3} maxLength="5000" />
        <div className="champ-large">
          <Alerte>{erreur}</Alerte>
          <div className="actions">
            <button type="button" onClick={onAnnuler}>Annuler</button>
            <button className="principal" disabled={envoi || !references}>Planifier</button>
          </div>
        </div>
      </fieldset>
    </form>
  )
}

export default Visites
