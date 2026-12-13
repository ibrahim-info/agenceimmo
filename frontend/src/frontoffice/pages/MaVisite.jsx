import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import Alerte from '../../components/Alerte'
import BadgeVisite from '../../components/BadgeVisite'
import Champ from '../../components/Champ'
import { visiteService } from '../../services/visiteService'
import { champDateHeure, dateHeure, heure } from '../../utils/format'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'

// Ce que le client voit de chaque statut
const EXPLICATIONS = {
  DEMANDEE: "Votre demande attend la réponse de l'agence. Vous pouvez encore changer le créneau souhaité.",
  PLANIFIEE: "L'agence a confirmé la visite. Un agent vous accompagnera.",
  EFFECTUEE: 'La visite a eu lieu.',
  ANNULEE: 'Cette visite est annulée.',
  REFUSEE: "L'agence n'a pas pu donner suite à cette demande. Vous pouvez proposer un autre créneau depuis la fiche du bien.",
}

// Détail d'une visite du client connecté : modification et annulation selon son statut
function MaVisite() {
  const { id } = useParams()
  const { donnees: visite, erreur, remplacer } = useChargement(() => visiteService.maVisite(id), [id])
  const [message, setMessage] = useState(useLocation().state?.message)
  const [action, setAction] = useState(null) // modifier ou annuler
  const [erreurAction, setErreurAction] = useState(null)

  if (erreur) return <><Alerte>{erreur.message}</Alerte><Link to="/mon-espace/visites">Retour à mes visites</Link></>
  if (!visite) return <p>Chargement…</p>

  function ouvrir(nom) {
    setErreurAction(null)
    setAction(action === nom ? null : nom)
  }

  async function executer(e, appel, texte) {
    e.preventDefault()
    setErreurAction(null)
    try {
      remplacer(await appel(lireFormulaire(e.target)))
      setAction(null)
      setMessage(texte)
    } catch (err) {
      setErreurAction(err)
    }
  }

  const demandee = visite.statut === 'DEMANDEE'
  const annulable = demandee || (visite.statut === 'PLANIFIEE' && visite.dateHeure.slice(0, 16) > champDateHeure())

  return (
    <>
      <Link to="/mon-espace/visites">Retour à mes visites</Link>
      <h1>Visite du {dateHeure(visite.dateHeure)}</h1>
      <p className="sous-titre"><BadgeVisite statut={visite.statut} /> {EXPLICATIONS[visite.statut]}</p>
      <Alerte type="succes">{message}</Alerte>

      <div className="actions">
        {demandee && (
          <button type="button" aria-expanded={action === 'modifier'} onClick={() => ouvrir('modifier')}>Modifier ma demande</button>
        )}
        {annulable && (
          <button type="button" className="danger" aria-expanded={action === 'annuler'} onClick={() => ouvrir('annuler')}>
            {demandee ? 'Annuler ma demande' : 'Annuler la visite'}
          </button>
        )}
      </div>

      {action === 'modifier' && (
        <section>
          <h2>Modifier ma demande</h2>
          <form onSubmit={(e) => executer(e, (v) => visiteService.modifierDemande(id, { ...v, bienId: visite.bien.id }),
            'Votre demande est modifiée.')}>
            <div className="ligne">
              <Champ label="Date et heure souhaitées" name="dateHeure" type="datetime-local" required min={champDateHeure()}
                defaultValue={champDateHeure(visite.dateHeure)} erreur={erreurAction?.champs.dateHeure} />
            </div>
            <Champ label="Message pour l'agence (facultatif)" name="message" lignes="3" maxLength="1000" large
              defaultValue={visite.messageClient ?? ''} erreur={erreurAction?.champs.message} />
            <div className="actions"><button className="principal">Enregistrer</button></div>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'annuler' && (
        <section>
          <h2>{demandee ? 'Annuler ma demande' : 'Annuler la visite'}</h2>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => visiteService.annulerMaVisite(id, v.motif),
            demandee ? 'Votre demande est annulée.' : 'La visite est annulée.')}>
            <Champ label="Motif" name="motif" required maxLength="255" erreur={erreurAction?.champs.motif} />
            <button className="danger">Confirmer l'annulation</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}

      <section>
        <h2>Détails</h2>
        <dl className="details">
          <div><dt>{demandee ? 'Créneau souhaité' : 'Créneau'}</dt><dd>{dateHeure(visite.dateHeure)}<small>jusqu'à {heure(visite.dateHeureFin)}</small></dd></div>
          <div><dt>Bien</dt><dd><Link to={`/biens/${visite.bien.id}`}>{visite.bien.titre}</Link><small>{visite.bien.reference} · {visite.bien.ville}</small></dd></div>
          {visite.agent && (
            <div><dt>Votre agent</dt><dd>{visite.agent.nomComplet}<small>{visite.agent.email}</small>{visite.agent.telephone && <small>{visite.agent.telephone}</small>}</dd></div>
          )}
          <div><dt>Demandée le</dt><dd>{dateHeure(visite.dateCreation)}</dd></div>
          {visite.motifRefus && <div><dt>Motif du refus</dt><dd>{visite.motifRefus}</dd></div>}
          {visite.motifAnnulation && (
            <div><dt>Annulée par {visite.annuleeParClient ? 'vous' : "l'agence"}</dt><dd>{visite.motifAnnulation}</dd></div>
          )}
        </dl>
        {visite.messageClient && (
          <>
            <h3>Votre message</h3>
            <p className="description">{visite.messageClient}</p>
          </>
        )}
      </section>
    </>
  )
}

export default MaVisite
