import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeContrat from '../../../components/BadgeContrat'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Champ from '../../../components/Champ'
import Conditions from '../../../components/ConditionsContrat'
import Echeancier from '../../../components/Echeancier'
import SituationVente from '../../../components/SituationVente'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { contratService } from '../../../services/contratService'
import { paiementService } from '../../../services/paiementService'
import { aujourdhui, montant, TYPES_OFFRE } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function ContratDetail() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const { donnees: contrat, erreur, remplacer } = useChargement(() => contratService.consulter(id), [id])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })
  const [action, setAction] = useState(null) // formulaire affiché : signer, terminer ou resilier
  const [erreurAction, setErreurAction] = useState(null)
  const location = contrat?.type === 'LOCATION'
  // L'échéancier existe à partir de la signature d'une location
  const { donnees: echeancier, erreur: erreurEcheancier, recharger } = useChargement(
    async () => (location && contrat.statut !== 'BROUILLON' ? contratService.echeancier(id) : null),
    [id, location, contrat?.statut])
  // Paiement du prix d'une vente, à partir de sa signature
  const { donnees: situationVente, erreur: erreurVente, remplacer: remplacerVente } = useChargement(
    async () => (contrat && !location && contrat.statut !== 'BROUILLON' ? paiementService.situationVente(id) : null),
    [id, location, contrat?.statut])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!contrat) return <p>Chargement…</p>

  function ouvrir(nom) {
    setErreurAction(null)
    setAction(action === nom ? null : nom)
  }

  // Exécute une action qui renvoie le contrat à jour
  async function executer(e, appel, texte) {
    e.preventDefault()
    setErreurAction(null)
    try {
      remplacer(await appel(lireFormulaire(e.target)))
      setAction(null)
      setMessage({ type: 'succes', texte })
    } catch (err) {
      setErreurAction(err)
    }
  }

  async function supprimer() {
    try {
      await contratService.supprimer(id)
      naviguer('/espace-pro/contrats', { state: { message: `Le brouillon ${contrat.numero} a été supprimé.` } })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function encaisser(echeance, paiement) {
    const resultat = await paiementService.encaisser(echeance.id, paiement)
    const recu = resultat.encaissements.at(-1)
    setMessage({ type: 'succes', texte: `Paiement enregistré : reçu ${recu.numeroRecu}.` })
    recharger()
  }

  async function encaisserVente(paiement) {
    const situation = await paiementService.encaisserVente(id, paiement)
    remplacerVente(situation)
    setMessage({ type: 'succes', texte: `Paiement enregistré : reçu ${situation.paiements.at(-1).numeroRecu}.` })
  }

  const lienRecu = (paiement) => `/espace-pro/paiements/recus/${paiement.id}`
  const champ = (name, valeurParDefaut) => ({ name, defaultValue: valeurParDefaut, erreur: erreurAction?.champs[name] })
  const brouillon = contrat.statut === 'BROUILLON'
  const actif = contrat.statut === 'ACTIF'
  const terme = location && contrat.dateFin <= aujourdhui()

  return (
    <>
      <Link to="/espace-pro/contrats">Retour aux contrats</Link>
      <div className="entete">
        <div>
          <h1>Contrat de {location ? 'location' : 'vente'} {contrat.numero}</h1>
          <p className="sous-titre">{TYPES_OFFRE[contrat.type]} <BadgeContrat statut={contrat.statut} /></p>
        </div>
        <p className="prix">Commission : {montant(contrat.commissionAgence)}</p>
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>

      {!lectureSeule(utilisateur) && <div className="actions">
        {brouillon && (
          <>
            <button type="button" className="principal" aria-expanded={action === 'signer'} onClick={() => ouvrir('signer')}>Signer</button>
            {contrat.agent.id === utilisateur.id && (
              <Link className="bouton" to={`/espace-pro/contrats/${id}/modifier`}>Modifier</Link>
            )}
            <BoutonConfirmation className="danger" onConfirm={supprimer} question={`Supprimer le brouillon ${contrat.numero} ?`}>
              Supprimer
            </BoutonConfirmation>
          </>
        )}
        {actif && (!location || terme) && (
          <button type="button" aria-expanded={action === 'terminer'} onClick={() => ouvrir('terminer')}>Terminer</button>
        )}
        {actif && location && (
          <button type="button" className="danger" aria-expanded={action === 'resilier'} onClick={() => ouvrir('resilier')}>Résilier</button>
        )}
      </div>}

      {action === 'signer' && (
        <section>
          <h2>Signature</h2>
          <p>Le bien passera au statut {location ? 'Loué' : 'Vendu'}{location && ' et les échéances de loyer seront générées'}.</p>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => contratService.activer(id, v.dateSignature), 'Le contrat est signé : il est actif.')}>
            <Champ label="Date de signature" type="date" required max={aujourdhui()} {...champ('dateSignature', aujourdhui())} />
            <button className="principal">Confirmer la signature</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'terminer' && (
        <section>
          <h2>Fin du contrat</h2>
          {location
            ? <p>Le bail est arrivé à son terme : le bien redeviendra disponible.</p>
            : <p>Indiquez la date du transfert de propriété. Le bien reste vendu.</p>}
          <form className="ligne" onSubmit={(e) => executer(e, (v) => contratService.terminer(id, v.dateTransfert ?? null), 'Le contrat est terminé.')}>
            {!location && (
              <Champ label="Date de transfert de propriété" type="date" required max={aujourdhui()}
                {...champ('dateTransfert', contrat.dateTransfert ?? aujourdhui())} />
            )}
            <button className="principal">Terminer le contrat</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'resilier' && (
        <section>
          <h2>Résiliation</h2>
          <p>Le bien redeviendra disponible ; les échéances postérieures à la résiliation et non réglées seront annulées.</p>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => contratService.resilier(id, v), 'Le contrat est résilié.')}>
            <Champ label="Date de résiliation" type="date" required max={aujourdhui()} {...champ('dateResiliation', aujourdhui())} />
            <Champ label="Motif" required maxLength="500" {...champ('motif', '')} />
            <button className="danger">Résilier le contrat</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}

      <Conditions contrat={contrat} lienBien={`/espace-pro/biens/${contrat.bien.id}`}
        lienProprietaire={`/espace-pro/proprietaires/${contrat.proprietaire.id}`} />

      {contrat.observations && (
        <section>
          <h2>Observations</h2>
          <p className="description">{contrat.observations}</p>
        </section>
      )}

      {location && !brouillon && (
        <section>
          <h2>Échéancier des loyers</h2>
          <Alerte>{erreurEcheancier?.message}</Alerte>
          {echeancier && <Echeancier echeancier={echeancier} onEncaisser={lectureSeule(utilisateur) ? null : encaisser} lienRecu={lienRecu} />}
        </section>
      )}

      {!location && !brouillon && (
        <section>
          <h2>Paiement du prix</h2>
          <Alerte>{erreurVente?.message}</Alerte>
          {situationVente && <SituationVente situation={situationVente} onEncaisser={lectureSeule(utilisateur) ? null : encaisserVente} lienRecu={lienRecu} />}
        </section>
      )}
    </>
  )
}

export default ContratDetail
