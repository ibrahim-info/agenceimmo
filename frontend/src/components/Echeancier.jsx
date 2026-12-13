import { Fragment, useState } from 'react'
import { Link } from 'react-router'
import BadgeEcheance from './BadgeEcheance'
import FormulairePaiement from './FormulairePaiement'
import { date, montant, MODES_PAIEMENT_LOYER, moisAnnee } from '../utils/format'

// Échéances d'un contrat de location. Avec « onEncaisser », chaque échéance non soldée peut être réglée,
// en une ou plusieurs fois (paiements partiels). « lienRecu » donne l'adresse du reçu d'un paiement.
function Echeancier({ echeancier, onEncaisser, lienRecu }) {
  const [ouverte, setOuverte] = useState(null) // échéance dont le formulaire d'encaissement est affiché
  const colonnes = onEncaisser ? 7 : 6

  if (echeancier.echeances.length === 0) return <p className="vide">Aucune échéance.</p>

  async function encaisser(paiement) {
    await onEncaisser(ouverte, paiement)
    setOuverte(null)
  }

  return (
    <>
      <dl className="repartition">
        <div><dt>Total dû</dt><dd>{montant(echeancier.totalDu)}</dd></div>
        <div><dt>Total payé</dt><dd>{montant(echeancier.totalPaye)}</dd></div>
        <div><dt>Reste à payer</dt><dd>{montant(echeancier.resteAPayer)}</dd></div>
      </dl>
      <table>
        <thead>
          <tr>
            <th>Mois</th><th>Échéance</th><th className="nombre">Dû</th><th className="nombre">Payé</th>
            <th className="nombre">Reste</th><th>Statut</th>{onEncaisser && <th>Action</th>}
          </tr>
        </thead>
        <tbody>
          {echeancier.echeances.map((echeance) => (
            <Fragment key={echeance.id}>
              <tr>
                <td>
                  {moisAnnee(echeance.mois, echeance.annee)}
                  {echeance.encaissements.map((enc) => (
                    <small key={enc.id}>
                      Reçu {lienRecu ? <Link to={lienRecu(enc)}>{enc.numeroRecu}</Link> : enc.numeroRecu} :{' '}
                      {montant(enc.montant)} le {date(enc.datePaiement)} ({MODES_PAIEMENT_LOYER[enc.modePaiement]})
                      {enc.dateCorrection && ' (corrigé)'}
                    </small>
                  ))}
                </td>
                <td data-label="Échéance">{date(echeance.dateEcheance)}</td>
                <td data-label="Dû" className="nombre">{montant(echeance.montantDu)}</td>
                <td data-label="Payé" className="nombre">{montant(echeance.montantPaye)}</td>
                <td data-label="Reste" className="nombre">{montant(echeance.resteAPayer)}</td>
                <td data-label="Statut"><BadgeEcheance echeance={echeance} /></td>
                {onEncaisser && (
                  <td>
                    {echeance.statut !== 'PAYE' && (
                      <button type="button" aria-expanded={ouverte?.id === echeance.id}
                        onClick={() => setOuverte(ouverte?.id === echeance.id ? null : echeance)}>
                        Encaisser
                      </button>
                    )}
                  </td>
                )}
              </tr>
              {ouverte?.id === echeance.id && (
                <tr>
                  <td colSpan={colonnes}>
                    <FormulairePaiement reste={echeance.resteAPayer} onEnregistrer={encaisser} onAnnuler={() => setOuverte(null)} />
                  </td>
                </tr>
              )}
            </Fragment>
          ))}
        </tbody>
      </table>
    </>
  )
}

export default Echeancier
