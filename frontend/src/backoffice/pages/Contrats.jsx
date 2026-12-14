import { useState } from 'react'
import { Link } from 'react-router'
import Alerte from '../../components/Alerte'
import BoutonConfirmation from '../../components/BoutonConfirmation'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { contratService } from '../../services/contratService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

const STATUTS = {
  BROUILLON: 'Brouillon',
  SIGNE: 'Signé',
  TERMINE: 'Terminé',
  RESILIE: 'Résilié',
}
const TYPES = { VENTE: 'Vente', LOCATION: 'Location' }
const montantTnd = new Intl.NumberFormat('fr-TN', { style: 'currency', currency: 'TND' })
const dateLocale = (valeur) => valeur ? new Date(`${valeur}T00:00:00`).toLocaleDateString('fr-FR') : '—'

function Contrats() {
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(
    () => contratService.rechercher({ ...filtres, size: 12 }),
    [cle],
  )
  const { donnees: references, erreur: erreurReferences } = useChargement(contratService.references, [])
  const [edition, setEdition] = useState(null)
  const [creation, setCreation] = useState(false)
  const [message, setMessage] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  async function enregistrer(valeurs) {
    setEnvoi(true)
    try {
      const { id } = edition ?? {}
      if (id) await contratService.modifier(id, valeurs)
      else await contratService.creer(valeurs)
      setEdition(null)
      setCreation(false)
      setMessage({ type: 'succes', texte: id ? 'Contrat modifié.' : 'Contrat créé en brouillon.' })
      recharger()
    } finally {
      setEnvoi(false)
    }
  }

  async function changerStatut(contrat, statut) {
    setMessage(null)
    try {
      await contratService.changerStatut(contrat.id, statut)
      setMessage({ type: 'succes', texte: `Contrat ${STATUTS[statut].toLowerCase()}.` })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function supprimer(contrat) {
    setMessage(null)
    try {
      await contratService.supprimer(contrat.id)
      setMessage({ type: 'succes', texte: 'Brouillon supprimé.' })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  return (
    <>
      <div className="entete">
        <h1>Contrats</h1>
        <button type="button" className="principal" onClick={() => { setEdition(null); setCreation(true) }}>
          Nouveau contrat
        </button>
      </div>
      <Alerte type={message?.type}>{message?.texte}</Alerte>
      <Alerte>{erreurReferences?.message}</Alerte>
      {(creation || edition) && (
        <FormulaireContrat
          key={edition?.id ?? 'nouveau'}
          contrat={edition}
          references={references}
          erreurReferences={erreurReferences}
          onSoumettre={enregistrer}
          onAnnuler={() => { setCreation(false); setEdition(null) }}
          envoi={envoi}
        />
      )}
      <div className="filtres">
        <Champ label="Type" vide="Tous" options={TYPES} value={filtres.typeOffre ?? ''}
          onChange={(e) => modifier('typeOffre', e.target.value)} />
        <Champ label="Statut" vide="Tous" options={STATUTS} value={filtres.statut ?? ''}
          onChange={(e) => modifier('statut', e.target.value)} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement des contrats…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucun contrat ne correspond à ces critères.</p>}
      {donnees?.content.length > 0 && (
        <>
          <div className="tableau-defilant">
            <table>
              <thead>
                <tr><th>Contrat</th><th>Bien</th><th>Client</th><th>Type</th><th>Montant</th><th>Période</th><th>Statut</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {donnees.content.map((contrat) => (
                  <tr key={contrat.id}>
                    <td data-label="Contrat">CTR-{contrat.id}<small>Créé le {dateLocale(contrat.dateCreation?.slice(0, 10))}</small></td>
                    <td data-label="Bien">{contrat.titreBien}<small>{contrat.referenceBien}</small></td>
                    <td data-label="Client">{contrat.clientNomComplet}</td>
                    <td data-label="Type">{TYPES[contrat.typeOffre]}</td>
                    <td data-label="Montant">{montantTnd.format(contrat.montant)}{contrat.typeOffre === 'LOCATION' && <small>par mois</small>}</td>
                    <td data-label="Période">
                      {dateLocale(contrat.dateDebut)} – {contrat.dateFin ? dateLocale(contrat.dateFin) : 'indéterminée'}
                      {contrat.dateSignature && <small>Signé le {dateLocale(contrat.dateSignature)}</small>}
                    </td>
                    <td data-label="Statut"><span className="badge">{STATUTS[contrat.statut]}</span></td>
                    <td><ActionsContrat
                      contrat={contrat}
                      onModifier={() => { setCreation(false); setEdition(contrat) }}
                      onChangerStatut={(statut) => changerStatut(contrat, statut)}
                      onSupprimer={() => supprimer(contrat)}
                    /></td>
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

function ActionsContrat({ contrat, onModifier, onChangerStatut, onSupprimer }) {
  return (
    <div className="actions">
      {contrat.statut === 'BROUILLON' && (
        <>
          <button type="button" onClick={onModifier}>Modifier</button>
          <BoutonConfirmation
            question="Signer ce contrat ? Le bien passera immédiatement au statut vendu ou loué."
            onConfirm={() => onChangerStatut('SIGNE')}
          >
            Signer
          </BoutonConfirmation>
          <BoutonConfirmation
            question="Supprimer définitivement ce brouillon ?"
            className="danger"
            onConfirm={onSupprimer}
          >
            Supprimer
          </BoutonConfirmation>
          <button type="button" onClick={() => onChangerStatut('RESILIE')}>Résilier</button>
        </>
      )}
      {contrat.statut === 'SIGNE' && (
        <>
          {contrat.typeOffre === 'LOCATION' && (
            <BoutonConfirmation
              question="Terminer le contrat ? Le bien redeviendra disponible."
              onConfirm={() => onChangerStatut('TERMINE')}
            >
              Terminer
            </BoutonConfirmation>
          )}
          <BoutonConfirmation
            question="Résilier le contrat et libérer le bien ?"
            className="danger"
            onConfirm={() => onChangerStatut('RESILIE')}
          >
            Résilier
          </BoutonConfirmation>
        </>
      )}
      <Link className="bouton" to={`/espace-pro/paiements?contratId=${contrat.id}`}>Paiements</Link>
    </div>
  )
}

function FormulaireContrat({ contrat, references, erreurReferences, onSoumettre, onAnnuler, envoi }) {
  const [erreur, setErreur] = useState(null)
  const [bienId, setBienId] = useState(String(contrat?.bienId ?? ''))
  const initialBien = references?.biens.find((bien) => bien.id === contrat?.bienId)
  const bienSelectionne = references?.biens.find((bien) => String(bien.id) === bienId)
    ?? initialBien
    ?? (contrat ? { typeOffre: contrat.typeOffre, montantIndicatif: contrat.montant } : undefined)

  const biensSource = [...(references?.biens ?? [])]
  if (contrat && !biensSource.some((bien) => bien.id === contrat.bienId)) {
    biensSource.push({
      id: contrat.bienId,
      reference: contrat.referenceBien,
      titre: contrat.titreBien,
      typeOffre: contrat.typeOffre,
      montantIndicatif: contrat.montant,
    })
  }
  const clientsSource = [...(references?.clients ?? [])]
  if (contrat && !clientsSource.some((client) => client.id === contrat.clientId)) {
    clientsSource.push({ id: contrat.clientId, nomComplet: contrat.clientNomComplet })
  }
  const agentsSource = [...(references?.agents ?? [])]
  if (contrat && !agentsSource.some((agent) => agent.id === contrat.agentId)) {
    agentsSource.push({ id: contrat.agentId, nomComplet: contrat.agentNomComplet })
  }
  const biens = Object.fromEntries(biensSource.map((bien) => [bien.id, `${bien.reference} — ${bien.titre}`]))
  const clients = Object.fromEntries(clientsSource.map((client) => [client.id, client.nomComplet]))
  const agents = Object.fromEntries(agentsSource.map((agent) => [agent.id, agent.nomComplet]))

  async function soumettre(e) {
    e.preventDefault()
    try {
      const valeurs = lireFormulaire(e.target)
      valeurs.bienId = Number(valeurs.bienId)
      valeurs.clientId = Number(valeurs.clientId)
      valeurs.agentId = Number(valeurs.agentId)
      await onSoumettre(valeurs)
    } catch (err) {
      setErreur(err.message)
    }
  }

  return (
    <form onSubmit={soumettre}>
      <fieldset>
        <legend>{contrat ? `Modifier CTR-${contrat.id}` : 'Nouveau contrat'}</legend>
        <Alerte>{erreurReferences?.message ?? (!references ? 'Chargement des choix…' : null)}</Alerte>
        <Champ label="Bien" name="bienId" required vide="Sélectionner" options={biens}
          value={bienId} onChange={(e) => {
            setBienId(e.target.value)
            const bien = references?.biens.find((item) => String(item.id) === e.target.value)
            if (bien?.montantIndicatif) e.currentTarget.form.elements.montant.value = bien.montantIndicatif
          }} />
        <Champ label="Client" name="clientId" required vide="Sélectionner" options={clients}
          defaultValue={contrat?.clientId ?? ''} />
        <Champ label="Agent" name="agentId" required vide="Sélectionner" options={agents}
          defaultValue={contrat?.agentId ?? ''} />
        <Champ label="Montant (TND)" name="montant" type="number" min="0.001" step="0.001" required
          defaultValue={contrat?.montant ?? bienSelectionne?.montantIndicatif ?? ''} />
        <Champ label="Date de début" name="dateDebut" type="date" required
          defaultValue={contrat?.dateDebut ?? ''} />
        {bienSelectionne?.typeOffre === 'LOCATION' && (
          <Champ label="Date de fin" name="dateFin" type="date" required
            defaultValue={contrat?.dateFin ?? ''} />
        )}
        <Champ label="Notes" name="notes" lignes={3} maxLength="5000"
          defaultValue={contrat?.notes ?? ''} large />
        <div className="champ-large">
          <Alerte>{erreur}</Alerte>
          <div className="actions">
            <button type="button" onClick={onAnnuler}>Annuler</button>
            <button className="principal" disabled={envoi || !references}>Enregistrer le brouillon</button>
          </div>
        </div>
      </fieldset>
    </form>
  )
}

export default Contrats
