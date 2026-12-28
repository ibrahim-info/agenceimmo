import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import SelecteurProprietaire from '../../../components/SelecteurProprietaire'
import { bienService } from '../../../services/bienService'
import { EQUIPEMENTS, TYPES_BIEN, TYPES_OFFRE } from '../../../utils/format'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function BienFormulaire() {
  const { id } = useParams()
  const { donnees: bien, erreur } = useChargement(async () => (id ? bienService.consulter(id) : {}), [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!bien) return <p>Chargement…</p>
  return <Formulaire bien={bien} />
}

function Formulaire({ bien }) {
  const naviguer = useNavigate()
  const [typeOffre, setTypeOffre] = useState(bien.typeOffre ?? 'VENTE')
  const [proprietaireId, setProprietaireId] = useState(bien.proprietaire?.id ?? '')
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const champ = (name) => ({ name, defaultValue: bien[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    valeurs.proprietaireId = Number(proprietaireId)
    // Cases à cocher, lues à part : lireFormulaire ne lit que des valeurs saisies
    const coches = (selecteur) => [...e.target.querySelectorAll(selecteur)]
    valeurs.equipements = coches('[data-equipement]:checked').map((c) => c.dataset.equipement)
    valeurs.opportunite = e.target.querySelector('#mise-opportunite').checked
    valeurs.prestige = e.target.querySelector('#mise-prestige').checked
    setEnvoi(true)
    setErreur(null)
    try {
      const enregistre = bien.id ? await bienService.modifier(bien.id, valeurs) : await bienService.creer(valeurs)
      naviguer(`/espace-pro/biens/${enregistre.id}`, { state: { message: 'Le bien a été enregistré.' } })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <h1>{bien.id ? `Modifier ${bien.reference}` : 'Ajouter un bien'}</h1>

      <fieldset>
        <legend>Description</legend>
        <Champ label="Titre" required minLength="5" maxLength="150" large {...champ('titre')} />
        <Champ label="Type de bien" required vide="Choisir un type" options={TYPES_BIEN} {...champ('typeBien')} />
        <Champ label="Date de mise en ligne" type="date" {...champ('dateMiseEnLigne')} />
        <Champ label="Description" lignes="4" maxLength="5000" large {...champ('description')} />
      </fieldset>

      <fieldset>
        <legend>Offre</legend>
        <Champ label="Type d'offre" name="typeOffre" required options={TYPES_OFFRE} value={typeOffre}
          onChange={(e) => setTypeOffre(e.target.value)} erreur={erreur?.champs.typeOffre} />
        {typeOffre === 'VENTE'
          ? <Champ key="vente" label="Prix de vente (TND)" type="number" required min="0.001" step="0.001" {...champ('prixVente')} />
          : <Champ key="location" label="Loyer mensuel (TND)" type="number" required min="0.001" step="0.001" {...champ('loyerMensuel')} />}
      </fieldset>

      <fieldset>
        <legend>Caractéristiques</legend>
        <Champ label="Superficie (m²)" type="number" required min="0.01" step="0.01" {...champ('superficie')} />
        <Champ label="Pièces" type="number" min="0" {...champ('nombrePieces')} />
        <Champ label="Chambres" type="number" min="0" {...champ('nombreChambres')} />
        <Champ label="Étage" type="number" min="0" {...champ('etage')} />
        <Champ label="Salles de bain" type="number" min="0" {...champ('nombreSallesBain')} />
      </fieldset>

      <fieldset>
        <legend>Équipements</legend>
        <div className="cases">
          {Object.entries(EQUIPEMENTS).map(([code, libelle]) => (
            <label key={code}>
              <input type="checkbox" data-equipement={code} defaultChecked={bien.equipements?.includes(code)} /> {libelle}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend>Mise en avant sur la page d'accueil</legend>
        <div className="cases">
          <label><input type="checkbox" id="mise-opportunite" defaultChecked={bien.opportunite} /> Meilleures opportunités</label>
          <label><input type="checkbox" id="mise-prestige" defaultChecked={bien.prestige} /> Biens de prestige</label>
        </div>
      </fieldset>

      <fieldset>
        <legend>Adresse</legend>
        <Champ label="Adresse" maxLength="255" large {...champ('adresse')} />
        <Champ label="Ville" required maxLength="255" {...champ('ville')} />
        <Champ label="Code postal" inputMode="numeric" pattern="\d{4}" title="4 chiffres" {...champ('codePostal')} />
        <Champ label="Emplacement sur la carte" maxLength="2000" large placeholder="Les Berges du Lac 2, ou un lien Google Maps"
          {...champ('emplacement')} />
        <p className="discret champ-large">
          Facultatif, visible par tous sur la fiche du bien. Écrivez le quartier, ou collez un lien Google Maps : la carte montre
          alors le point exact du lien. Vide, elle montre la ville. L'adresse, elle, n'est pas publiée.
        </p>
      </fieldset>

      <fieldset>
        <legend>Propriétaire</legend>
        <SelecteurProprietaire value={proprietaireId} actuel={bien.proprietaire}
          onChange={(e) => setProprietaireId(e.target.value)} erreur={erreur?.champs.proprietaireId} />
      </fieldset>

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <Link className="bouton" to={bien.id ? `/espace-pro/biens/${bien.id}` : '/espace-pro/biens'}>Annuler</Link>
        <button className="principal" disabled={envoi}>Enregistrer</button>
      </div>
    </form>
  )
}

export default BienFormulaire
