import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import BadgeVisite from '../../../components/BadgeVisite'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Champ from '../../../components/Champ'
import ChampAgent from '../../../components/ChampAgent'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { visiteService } from '../../../services/visiteService'
import { champDateHeure, dateHeure, DUREES_VISITE, heure } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function VisiteDetail() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const { utilisateur } = useAuth()
  const { donnees: visite, erreur, remplacer } = useChargement(() => visiteService.consulter(id), [id])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })
  const [action, setAction] = useState(null) // formulaire affiché : confirmer, refuser, reprogrammer, cloturer, annuler
  const [erreurAction, setErreurAction] = useState(null)

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!visite) return <p>Chargement…</p>

  function ouvrir(nom) {
    setErreurAction(null)
    setAction(action === nom ? null : nom)
  }

  // Exécute une action qui renvoie la visite à jour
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

  async function enregistrerCommentaire(e) {
    e.preventDefault()
    try {
      remplacer(await visiteService.commenter(id, lireFormulaire(e.target).commentaire))
      setMessage({ type: 'succes', texte: 'Le compte rendu est enregistré.' })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.champs?.commentaire ?? err.message })
    }
  }

  async function supprimer() {
    try {
      await visiteService.supprimer(id)
      naviguer('/espace-pro/visites', { state: { message: 'La visite a été supprimée.' } })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  const champ = (name, valeurParDefaut) => ({ name, defaultValue: valeurParDefaut, erreur: erreurAction?.champs[name] })
  const demandee = visite.statut === 'DEMANDEE'
  const planifiee = visite.statut === 'PLANIFIEE'
  const commencee = visite.dateHeure.slice(0, 16) <= champDateHeure()
  // Créneau et durée, communs à la confirmation et à la reprogrammation
  const creneau = (
    <>
      <Champ label="Date et heure" type="datetime-local" required min={champDateHeure()} {...champ('dateHeure', champDateHeure(visite.dateHeure))} />
      <Champ label="Durée" options={DUREES_VISITE} {...champ('dureeMinutes', visite.dureeMinutes)} />
      <ChampAgent defaultValue={visite.agent?.id} erreur={erreurAction?.champs.agentId} />
    </>
  )
  const nombres = (v) => ({ ...v, dureeMinutes: Number(v.dureeMinutes), agentId: v.agentId ? Number(v.agentId) : null })

  return (
    <>
      <Link to="/espace-pro/visites">Retour aux visites</Link>
      <div className="entete">
        <div>
          <h1>Visite du {dateHeure(visite.dateHeure)}</h1>
          <p className="sous-titre">
            {visite.bien.titre} <BadgeVisite statut={visite.statut} />
          </p>
        </div>
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>

      {!lectureSeule(utilisateur) && <div className="actions">
        {demandee && (
          <>
            <button type="button" className="principal" aria-expanded={action === 'confirmer'} onClick={() => ouvrir('confirmer')}>Confirmer la demande</button>
            <button type="button" className="danger" aria-expanded={action === 'refuser'} onClick={() => ouvrir('refuser')}>Refuser</button>
          </>
        )}
        {planifiee && (
          <>
            {commencee && (
              <button type="button" className="principal" aria-expanded={action === 'cloturer'} onClick={() => ouvrir('cloturer')}>Marquer effectuée</button>
            )}
            <button type="button" aria-expanded={action === 'reprogrammer'} onClick={() => ouvrir('reprogrammer')}>Reprogrammer</button>
            <button type="button" className="danger" aria-expanded={action === 'annuler'} onClick={() => ouvrir('annuler')}>Annuler la visite</button>
            {!visite.demandeeParClient && (
              <BoutonConfirmation className="danger" onConfirm={supprimer} question="Supprimer cette visite saisie par erreur ?">
                Supprimer
              </BoutonConfirmation>
            )}
          </>
        )}
      </div>}

      {action === 'confirmer' && (
        <section>
          <h2>Confirmer la demande</h2>
          <p>Gardez le créneau souhaité par le client ou proposez-en un autre. Le bien et l'agent doivent être libres.</p>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => visiteService.confirmer(id, nombres(v)), 'La visite est planifiée.')}>
            {creneau}
            <button className="principal">Confirmer</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'refuser' && (
        <section>
          <h2>Refuser la demande</h2>
          <p>Le client verra ce motif dans son espace.</p>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => visiteService.refuser(id, v.motif), 'La demande est refusée.')}>
            <Champ label="Motif" required maxLength="255" {...champ('motif', '')} />
            <button className="danger">Refuser la demande</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'reprogrammer' && (
        <section>
          <h2>Reprogrammer</h2>
          <form className="ligne" onSubmit={(e) => executer(e,
            (v) => visiteService.reprogrammer(id, { ...nombres(v), bienId: visite.bien.id, clientId: visite.client.id }),
            'La visite est reprogrammée.')}>
            {creneau}
            <button className="principal">Enregistrer</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'cloturer' && (
        <section>
          <h2>Compte rendu de la visite</h2>
          <form onSubmit={(e) => executer(e,
            (v) => visiteService.cloturer(id, { ...v, interesse: v.interesse === 'true' }), 'La visite est marquée effectuée.')}>
            <div className="ligne">
              <Champ label="Le client est-il intéressé ?" required vide="Choisir" options={{ true: 'Oui', false: 'Non' }} {...champ('interesse', '')} />
            </div>
            <Champ label="Compte rendu" lignes="4" maxLength="5000" large {...champ('commentaire', visite.commentaire ?? '')} />
            <div className="actions"><button className="principal">Marquer effectuée</button></div>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}
      {action === 'annuler' && (
        <section>
          <h2>Annuler la visite</h2>
          <form className="ligne" onSubmit={(e) => executer(e, (v) => visiteService.annuler(id, v.motif), 'La visite est annulée.')}>
            <Champ label="Motif" required maxLength="255" {...champ('motif', '')} />
            <button className="danger">Annuler la visite</button>
          </form>
          <Alerte>{erreurAction?.message}</Alerte>
        </section>
      )}

      <section>
        <h2>Détails</h2>
        <dl className="details">
          <div><dt>{demandee ? 'Créneau souhaité' : 'Créneau'}</dt><dd>{dateHeure(visite.dateHeure)}<small>jusqu'à {heure(visite.dateHeureFin)} ({visite.dureeMinutes} min)</small></dd></div>
          <div><dt>Bien</dt><dd><Link to={`/espace-pro/biens/${visite.bien.id}`}>{visite.bien.titre}</Link><small>{visite.bien.reference} · {visite.bien.ville}</small></dd></div>
          <div><dt>Client</dt><dd>{visite.client.nomComplet}<small>{visite.client.email}</small>{visite.client.telephone && <small>{visite.client.telephone}</small>}</dd></div>
          <div><dt>Agent</dt><dd>{visite.agent ? visite.agent.nomComplet : 'À désigner à la confirmation'}{visite.agent?.id === utilisateur.id && <small>vous</small>}</dd></div>
          <div><dt>Origine</dt><dd>{visite.demandeeParClient ? 'Demande du client' : "Planifiée par l'agence"}<small>le {dateHeure(visite.dateCreation)}</small></dd></div>
          {visite.interesse !== null && <div><dt>Client intéressé</dt><dd>{visite.interesse ? 'Oui' : 'Non'}</dd></div>}
          {visite.motifRefus && <div><dt>Motif du refus</dt><dd>{visite.motifRefus}</dd></div>}
          {visite.motifAnnulation && (
            <div><dt>Annulée par {visite.annuleeParClient ? 'le client' : "l'agence"}</dt><dd>{visite.motifAnnulation}</dd></div>
          )}
        </dl>
        {visite.messageClient && (
          <>
            <h3>Message du client</h3>
            <p className="description">{visite.messageClient}</p>
          </>
        )}
      </section>

      {/* RG-V7 : le compte rendu reste modifiable quel que soit le statut ; le client ne le voit jamais */}
      <section>
        <h2>Compte rendu interne</h2>
        {lectureSeule(utilisateur) ? (
          <p className="description">{visite.commentaire || 'Aucun compte rendu.'}</p>
        ) : (
          <form onSubmit={enregistrerCommentaire} key={visite.commentaire}>
            <Champ label="Notes de l'agent (non visibles par le client)" name="commentaire" lignes="4" maxLength="5000" large
              defaultValue={visite.commentaire ?? ''} />
            <div className="actions"><button>Enregistrer le compte rendu</button></div>
          </form>
        )}
      </section>
    </>
  )
}

export default VisiteDetail
