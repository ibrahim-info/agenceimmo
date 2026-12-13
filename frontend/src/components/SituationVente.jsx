import { useState } from 'react'
import { Link } from 'react-router'
import BadgeEcheance from './BadgeEcheance'
import FormulairePaiement from './FormulairePaiement'
import { date, montant, MODES_PAIEMENT_LOYER } from '../utils/format'

// Paiement du prix d'une vente : montants, paiements reçus et, avec « onEncaisser », saisie d'un paiement.
function SituationVente({ situation, onEncaisser, lienRecu }) {
  const [saisie, setSaisie] = useState(false)

  async function encaisser(paiement) {
    await onEncaisser(paiement)
    setSaisie(false)
  }

  return (
    <>
      <dl className="repartition">
        <div><dt>Prix convenu</dt><dd>{montant(situation.prixConvenu)}</dd></div>
        <div><dt>Total payé</dt><dd>{montant(situation.totalPaye)}</dd></div>
        <div><dt>Reste à payer</dt><dd>{montant(situation.resteAPayer)}</dd></div>
        <div><dt>Situation</dt><dd><BadgeEcheance echeance={situation} /></dd></div>
      </dl>
      {situation.paiements.length === 0
        ? <p className="vide">Aucun paiement reçu pour le moment.</p>
        : (
          <table>
            <thead><tr><th>Reçu</th><th>Date</th><th>Mode</th><th className="nombre">Montant</th></tr></thead>
            <tbody>
              {situation.paiements.map((p) => (
                <tr key={p.id}>
                  <td>{lienRecu ? <Link to={lienRecu(p)}>{p.numeroRecu}</Link> : p.numeroRecu}{p.dateCorrection && <small>corrigé</small>}</td>
                  <td data-label="Date">{date(p.datePaiement)}</td>
                  <td data-label="Mode">{MODES_PAIEMENT_LOYER[p.modePaiement]}</td>
                  <td data-label="Montant" className="nombre">{montant(p.montant)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      {onEncaisser && situation.resteAPayer > 0 && (
        saisie
          ? <FormulairePaiement reste={situation.resteAPayer} onEnregistrer={encaisser} onAnnuler={() => setSaisie(false)} />
          : <div className="actions"><button type="button" className="principal" onClick={() => setSaisie(true)}>Enregistrer un paiement</button></div>
      )}
    </>
  )
}

export default SituationVente
