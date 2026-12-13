import { useState } from 'react'
import Alerte from './Alerte'
import Champ from './Champ'
import { aujourdhui, MODES_PAIEMENT_LOYER } from '../utils/format'
import { lireFormulaire } from '../utils/formulaire'

// Saisie d'un paiement reçu (loyer ou vente), total ou partiel : le montant proposé est le reste à payer.
function FormulairePaiement({ reste, onEnregistrer, onAnnuler }) {
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  async function enregistrer(e) {
    e.preventDefault()
    setEnvoi(true)
    setErreur(null)
    try {
      await onEnregistrer(lireFormulaire(e.target))
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <>
      <form className="filtres" onSubmit={enregistrer}>
        <Champ label="Montant (TND)" name="montant" type="number" required min="0.001" step="0.001"
          max={reste} defaultValue={reste} erreur={erreur?.champs.montant} />
        <Champ label="Date du paiement" name="datePaiement" type="date" required max={aujourdhui()}
          defaultValue={aujourdhui()} erreur={erreur?.champs.datePaiement} />
        <Champ label="Mode" name="modePaiement" required options={MODES_PAIEMENT_LOYER}
          erreur={erreur?.champs.modePaiement} />
        <Champ label="Observation (interne)" name="observation" maxLength="500" erreur={erreur?.champs.observation} />
        <div className="actions">
          {onAnnuler && <button type="button" onClick={onAnnuler}>Annuler</button>}
          <button className="principal" disabled={envoi}>Enregistrer le paiement</button>
        </div>
      </form>
      <Alerte>{erreur?.message}</Alerte>
    </>
  )
}

export default FormulairePaiement
