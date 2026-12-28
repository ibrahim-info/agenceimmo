import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import { actualiteService } from '../../../services/actualiteService'
import { TYPES_ACTUALITE } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function ActualiteFormulaire() {
  const { id } = useParams()
  const { donnees, erreur } = useChargement(async () => (id ? actualiteService.consulter(id) : {}), [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!donnees) return <p>Chargement…</p>
  return <Formulaire actualite={donnees} />
}

function Formulaire({ actualite }) {
  const naviguer = useNavigate()
  const [type, setType] = useState(actualite.type ?? 'EVENEMENT')
  const [debut, setDebut] = useState(actualite.dateDebut ?? '')
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const champ = (name) => ({ name, defaultValue: actualite[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    valeurs.publiee = valeurs.publiee === 'true'
    setEnvoi(true)
    setErreur(null)
    try {
      await (actualite.id ? actualiteService.modifier(actualite.id, valeurs) : actualiteService.creer(valeurs))
      naviguer('/espace-pro/actualites', {
        state: { message: valeurs.publiee ? 'Enregistré et publié.' : 'Enregistré en brouillon.' },
      })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <h1>{actualite.id ? `Modifier « ${actualite.titre} »` : 'Ajouter une actualité ou un événement'}</h1>

      <fieldset>
        <legend>Contenu</legend>
        <Champ label="Type" name="type" required options={TYPES_ACTUALITE} value={type} onChange={(e) => setType(e.target.value)}
          erreur={erreur?.champs.type} />
        <Champ label="Publication" name="publiee" required defaultValue={String(actualite.publiee ?? false)}
          options={{ false: 'Brouillon, non visible', true: 'Publié sur le site' }} />
        <Champ label="Titre" required maxLength="150" large placeholder="Rencontrons-nous à Paris" {...champ('titre')} />
        <Champ label="Texte" required lignes="5" maxLength="2000" large {...champ('texte')} />
      </fieldset>

      {type === 'EVENEMENT' && (
        <fieldset>
          <legend>Événement</legend>
          <Champ label="Date de début" name="dateDebut" type="date" required value={debut} onChange={(e) => setDebut(e.target.value)}
            erreur={erreur?.champs.dateDebut} />
          <Champ label="Date de fin (si plusieurs jours)" type="date" min={debut || undefined} {...champ('dateFin')} />
          <Champ label="Lieu" required maxLength="255" large {...champ('lieu')} />
          <Champ label="Informations pratiques" maxLength="255" large
            placeholder="Rendez-vous de 30 minutes, gratuit et sans engagement." {...champ('infosPratiques')} />
        </fieldset>
      )}

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <Link className="bouton" to="/espace-pro/actualites">Annuler</Link>
        <button className="principal" disabled={envoi}>Enregistrer</button>
      </div>
    </form>
  )
}

export default ActualiteFormulaire
