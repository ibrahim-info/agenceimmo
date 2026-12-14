import { useState } from 'react'
import Alerte from '../../components/Alerte'
import BoutonConfirmation from '../../components/BoutonConfirmation'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { contratService } from '../../services/contratService'
import { paiementService } from '../../services/paiementService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

const STATUTS = { EN_ATTENTE: 'En attente', PAYE: 'Payé', ANNULE: 'Annulé' }
const MODES = {
  ESPECES: 'Espèces',
  CHEQUE: 'Chèque',
  VIREMENT: 'Virement',
  CARTE: 'Carte',
  AUTRE: 'Autre',
}
const montantTnd = new Intl.NumberFormat('fr-TN', { style: 'currency', currency: 'TND' })
const dateLocale = (valeur) => valeur ? new Date(`${valeur}T00:00:00`).toLocaleDateString('fr-FR') : '—'
const aujourdHui = new Date().toISOString().slice(0, 10)

function Paiements() {
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(
    () => paiementService.rechercher({ ...filtres, size: 12 }),
    [cle],
  )
  const { donnees: contrats, erreur: erreurContrats } = useChargement(
    () => contratService.rechercher({ page: 0, size: 2000, statut: 'SIGNE' }),
    [],
  )
  const [creation, setCreation] = useState(false)
  const [edition, setEdition] = useState(null)
  const [encaissement, setEncaissement] = useState(null)
  const [message, setMessage] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  async function enregistrer(valeurs) {
    setEnvoi(true)
    try {
      if (edition) await paiementService.modifier(edition.id, valeurs)
      else await paiementService.creer({ ...valeurs, contratId: Number(valeurs.contratId) })
      setEdition(null)
      setCreation(false)
      setMessage({ type: 'succes', texte: edition ? 'Paiement modifié.' : 'Paiement ajouté.' })
      recharger()
    } finally {
      setEnvoi(false)
    }
  }

  async function changerStatut(paiement, statut, modePaiement = null) {
    setMessage(null)
    try {
      await paiementService.changerStatut(paiement.id, statut, modePaiement)
      setEncaissement(null)
      setMessage({ type: 'succes', texte: `Paiement ${STATUTS[statut].toLowerCase()}.` })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function supprimer(paiement) {
    setMessage(null)
    try {
      await paiementService.supprimer(paiement.id)
      setMessage({ type: 'succes', texte: 'Paiement en attente supprimé.' })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  return (
    <>
      <div className="entete">
        <h1>Paiements</h1>
        <button type="button" className="principal" onClick={() => { setEdition(null); setCreation(true) }}>
          Enregistrer un paiement
        </button>
      </div>
      <Alerte type={message?.type}>{message?.texte}</Alerte>
      <Alerte>{erreurContrats?.message}</Alerte>
      {(creation || edition) && (
        <FormulairePaiement
          paiement={edition}
          contrats={contrats?.content ?? []}
          onSoumettre={enregistrer}
          onAnnuler={() => { setCreation(false); setEdition(null) }}
          envoi={envoi}
        />
      )}
      <div className="filtres">
        <Champ label="Statut" vide="Tous" options={STATUTS} value={filtres.statut ?? ''}
          onChange={(e) => modifier('statut', e.target.value)} />
        <Champ label="Échéance à partir du" type="date" value={filtres.dateDebut ?? ''}
          onChange={(e) => modifier('dateDebut', e.target.value)} />
        <Champ label="Échéance jusqu’au" type="date" value={filtres.dateFin ?? ''}
          onChange={(e) => modifier('dateFin', e.target.value)} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement des paiements…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucun paiement ne correspond à ces critères.</p>}
      {donnees?.content.length > 0 && (
        <>
          <div className="tableau-defilant">
            <table>
              <thead>
                <tr><th>Contrat</th><th>Client</th><th>Montant</th><th>Échéance</th><th>Règlement</th><th>Statut</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {donnees.content.map((paiement) => (
                  <tr key={paiement.id}>
                    <td data-label="Contrat">CTR-{paiement.contratId}<small>{paiement.referenceBien}</small></td>
                    <td data-label="Client">{paiement.clientNomComplet}</td>
                    <td data-label="Montant">{montantTnd.format(paiement.montant)}</td>
                    <td data-label="Échéance">{dateLocale(paiement.dateEcheance)}</td>
                    <td data-label="Règlement">{paiement.datePaiement
                      ? `${dateLocale(paiement.datePaiement)} · ${MODES[paiement.modePaiement] ?? ''}`
                      : '—'}</td>
                    <td data-label="Statut">
                      <span className="badge">
                        {paiement.statut === 'EN_ATTENTE' && paiement.dateEcheance < aujourdHui
                          ? 'En retard'
                          : STATUTS[paiement.statut]}
                      </span>
                    </td>
                    <td>
                      <ActionsPaiement
                        paiement={paiement}
                        onModifier={() => { setCreation(false); setEdition(paiement) }}
                        onEncaisser={() => setEncaissement(paiement)}
                        onAnnuler={() => changerStatut(paiement, 'ANNULE')}
                        onSupprimer={() => supprimer(paiement)}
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
      {encaissement && (
        <FormulaireEncaissement
          paiement={encaissement}
          onAnnuler={() => setEncaissement(null)}
          onSoumettre={(mode) => changerStatut(encaissement, 'PAYE', mode)}
        />
      )}
    </>
  )
}

function ActionsPaiement({ paiement, onModifier, onEncaisser, onAnnuler, onSupprimer }) {
  if (paiement.statut !== 'EN_ATTENTE') return null
  return (
    <div className="actions">
      <button type="button" onClick={onModifier}>Modifier</button>
      <button type="button" onClick={onEncaisser}>Marquer payé</button>
      <BoutonConfirmation question="Annuler ce paiement en attente ?" onConfirm={onAnnuler}>
        Annuler
      </BoutonConfirmation>
      <BoutonConfirmation
        question="Supprimer définitivement ce paiement en attente ?"
        className="danger"
        onConfirm={onSupprimer}
      >
        Supprimer
      </BoutonConfirmation>
    </div>
  )
}

function FormulairePaiement({ paiement, contrats, onSoumettre, onAnnuler, envoi }) {
  const [erreur, setErreur] = useState(null)

  async function soumettre(e) {
    e.preventDefault()
    try {
      const valeurs = lireFormulaire(e.target)
      if (!paiement) valeurs.contratId = Number(valeurs.contratId)
      await onSoumettre(valeurs)
    } catch (err) {
      setErreur(err.message)
    }
  }

  const choixContrats = Object.fromEntries(contrats.map((contrat) => [
    contrat.id,
    `CTR-${contrat.id} · ${contrat.referenceBien} · ${contrat.clientNomComplet}`,
  ]))

  return (
    <form onSubmit={soumettre}>
      <fieldset>
        <legend>{paiement ? `Modifier le paiement de CTR-${paiement.contratId}` : 'Nouveau paiement manuel'}</legend>
        {!paiement && (
          <Champ label="Contrat signé" name="contratId" required vide="Sélectionner" options={choixContrats} />
        )}
        {!paiement && contrats.length === 0 && (
          <p className="vide">Aucun contrat signé disponible pour recevoir un paiement.</p>
        )}
        <Champ label="Montant (TND)" name="montant" type="number" min="0.001" step="0.001" required
          defaultValue={paiement?.montant ?? ''} />
        <Champ label="Date d’échéance" name="dateEcheance" type="date" required
          defaultValue={paiement?.dateEcheance ?? ''} />
        <div className="champ-large">
          <Alerte>{erreur}</Alerte>
          <div className="actions">
            <button type="button" onClick={onAnnuler}>Annuler</button>
            <button className="principal" disabled={envoi || (!paiement && contrats.length === 0)}>
              Enregistrer
            </button>
          </div>
        </div>
      </fieldset>
    </form>
  )
}

function FormulaireEncaissement({ paiement, onAnnuler, onSoumettre }) {
  const [erreur, setErreur] = useState(null)

  async function soumettre(e) {
    e.preventDefault()
    try {
      const valeurs = lireFormulaire(e.target)
      await onSoumettre(valeurs.modePaiement)
    } catch (err) {
      setErreur(err.message)
    }
  }

  return (
    <form onSubmit={soumettre}>
      <fieldset>
        <legend>Enregistrer le règlement de {montantTnd.format(paiement.montant)}</legend>
        <Champ label="Mode de paiement" name="modePaiement" required vide="Sélectionner" options={MODES} />
        <p>La date de règlement sera enregistrée à aujourd’hui ({dateLocale(aujourdHui)}).</p>
        <Alerte>{erreur}</Alerte>
        <div className="actions">
          <button type="button" onClick={onAnnuler}>Annuler</button>
          <button className="principal">Confirmer le paiement</button>
        </div>
      </fieldset>
    </form>
  )
}

export default Paiements
