import { useState } from 'react'
import { Link } from 'react-router'
import Alerte from './Alerte'
import Champ from './Champ'
import { useAuth } from '../contexts/AuthContext'
import { paiementService } from '../services/paiementService'
import { aujourdhui, date, dateHeure, montant, MODES_PAIEMENT_LOYER, objetPaiement } from '../utils/format'
import { lireFormulaire } from '../utils/formulaire'
import { useChargement } from '../utils/useChargement'
import { AGENCE } from '../utils/agence'

// Reçu d'un paiement, imprimable (ou enregistrable en PDF depuis le navigateur).
// « client » : vue de l'espace client ; sinon vue du back-office, avec la correction réservée à l'administrateur.
function Recu({ id, client }) {
  const { utilisateur } = useAuth()
  const { donnees: recu, erreur, remplacer } = useChargement(
    () => (client ? paiementService.monRecu(id) : paiementService.recu(id)), [id, client])
  const [correction, setCorrection] = useState(false)
  const [erreurCorrection, setErreurCorrection] = useState(null)
  const [message, setMessage] = useState(null)

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!recu) return <p>Chargement…</p>

  const { paiement } = recu
  const { contrat } = paiement
  const retour = client
    ? <Link to="/mon-espace/paiements">Retour à mes paiements</Link>
    : <Link to={`/espace-pro/contrats/${contrat.id}`}>Retour au contrat {contrat.numero}</Link>

  async function corriger(e) {
    e.preventDefault()
    setErreurCorrection(null)
    try {
      remplacer(await paiementService.corriger(id, lireFormulaire(e.target)))
      setCorrection(false)
      setMessage('Le paiement est corrigé ; le numéro de reçu ne change pas.')
    } catch (err) {
      setErreurCorrection(err)
    }
  }

  return (
    <>
      <div className="sans-impression">
        {retour}
        <div className="actions">
          <button type="button" className="principal" onClick={() => window.print()}>Imprimer le reçu</button>
          {!client && utilisateur.role === 'ADMIN' && (
            <button type="button" aria-expanded={correction} onClick={() => setCorrection(!correction)}>Corriger ce paiement</button>
          )}
        </div>
        <Alerte type="succes">{message}</Alerte>
        {correction && (
          <section>
            <h2>Corriger le paiement</h2>
            <p>Réservé à l'administrateur (RG-L7). Le motif est conservé avec le paiement.</p>
            <form className="filtres" onSubmit={corriger}>
              <Champ label="Montant (TND)" name="montant" type="number" required min="0.001" step="0.001"
                defaultValue={paiement.montant} erreur={erreurCorrection?.champs.montant} />
              <Champ label="Date du paiement" name="datePaiement" type="date" required max={aujourdhui()}
                defaultValue={paiement.datePaiement} erreur={erreurCorrection?.champs.datePaiement} />
              <Champ label="Mode" name="modePaiement" required options={MODES_PAIEMENT_LOYER}
                defaultValue={paiement.modePaiement} erreur={erreurCorrection?.champs.modePaiement} />
              <Champ label="Motif de la correction" name="motif" required maxLength="500" erreur={erreurCorrection?.champs.motif} />
              <div className="actions"><button className="principal">Enregistrer la correction</button></div>
            </form>
            <Alerte>{erreurCorrection?.message}</Alerte>
          </section>
        )}
      </div>

      <article className="recu">
        <header>
          <strong>{AGENCE.nom}</strong>
          <h1>Reçu n° {paiement.numeroRecu}</h1>
        </header>
        <dl className="details">
          <div><dt>Objet</dt><dd>{objetPaiement(paiement)}</dd></div>
          <div><dt>Montant reçu</dt><dd className="prix">{montant(paiement.montant)}</dd></div>
          <div><dt>Date du paiement</dt><dd>{date(paiement.datePaiement)}</dd></div>
          <div><dt>Mode</dt><dd>{MODES_PAIEMENT_LOYER[paiement.modePaiement]}</dd></div>
          <div><dt>Reçu de</dt><dd>{contrat.client.nomComplet}</dd></div>
          <div><dt>Contrat</dt><dd>{contrat.numero}</dd></div>
          <div><dt>Bien</dt><dd>{contrat.bien.titre}<small>{contrat.bien.reference} · {contrat.bien.ville}</small></dd></div>
          <div><dt>Propriétaire</dt><dd>{contrat.proprietaire.nomComplet}</dd></div>
          <div><dt>Agent</dt><dd>{recu.agent}</dd></div>
        </dl>
        <dl className="repartition">
          <div><dt>{paiement.mois ? 'Loyer dû' : 'Prix convenu'}</dt><dd>{montant(recu.montantTotal)}</dd></div>
          <div><dt>Total réglé à ce jour</dt><dd>{montant(recu.totalPaye)}</dd></div>
          <div><dt>Reste à payer</dt><dd>{montant(recu.resteAPayer)}</dd></div>
        </dl>
        {paiement.observation && <p><strong>Observation :</strong> {paiement.observation}</p>}
        {paiement.dateCorrection && (
          <p className="sous-titre">
            Paiement corrigé le {dateHeure(paiement.dateCorrection)}{paiement.motifCorrection && ` : ${paiement.motifCorrection}`}
          </p>
        )}
      </article>
    </>
  )
}

export default Recu
