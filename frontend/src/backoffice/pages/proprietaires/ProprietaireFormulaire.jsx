import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import { proprietaireService } from '../../../services/proprietaireService'
import { lireFormulaire } from '../../../utils/formulaire'
import { useChargement } from '../../../utils/useChargement'

function ProprietaireFormulaire() {
  const { id } = useParams()
  const { donnees, erreur } = useChargement(async () => (id ? proprietaireService.consulter(id) : {}), [id])

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!donnees) return <p>Chargement…</p>
  return <Formulaire proprietaire={donnees} />
}

function Formulaire({ proprietaire }) {
  const naviguer = useNavigate()
  const [typePersonne, setTypePersonne] = useState(proprietaire.typePersonne ?? 'PHYSIQUE')
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const champ = (name) => ({ name, defaultValue: proprietaire[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    setEnvoi(true)
    setErreur(null)
    try {
      const enregistre = proprietaire.id
        ? await proprietaireService.modifier(proprietaire.id, valeurs)
        : await proprietaireService.creer(valeurs)
      naviguer(`/espace-pro/proprietaires/${enregistre.id}`, { state: { message: 'Le propriétaire a été enregistré.' } })
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <h1>{proprietaire.id ? `Modifier ${proprietaire.nomComplet}` : 'Ajouter un propriétaire'}</h1>

      <fieldset>
        <legend>Identité</legend>
        <Champ label="Type" name="typePersonne" required options={{ PHYSIQUE: 'Particulier', MORALE: 'Société' }}
          value={typePersonne} onChange={(e) => setTypePersonne(e.target.value)} large />
        {typePersonne === 'PHYSIQUE' ? (
          <>
            <Champ label="Prénom" required maxLength="255" {...champ('prenom')} />
            <Champ label="Nom" required maxLength="255" {...champ('nom')} />
            <Champ label="CIN" inputMode="numeric" pattern="\d{8}" title="8 chiffres" {...champ('cin')} />
          </>
        ) : (
          <>
            <Champ label="Raison sociale" required maxLength="255" {...champ('raisonSociale')} />
            <Champ label="Matricule fiscal" maxLength="30" {...champ('matriculeFiscal')} />
          </>
        )}
      </fieldset>

      <fieldset>
        <legend>Coordonnées</legend>
        <Champ label="Téléphone" type="tel" required pattern="(\+216 ?)?[2-57-9]\d ?\d{3} ?\d{3}"
          title="Numéro tunisien, par exemple 22 123 456" placeholder="22 123 456" {...champ('telephone')} />
        <Champ label="Email" type="email" maxLength="255" {...champ('email')} />
        <Champ label="Adresse" maxLength="255" large {...champ('adresse')} />
      </fieldset>

      <Alerte>{erreur?.message}</Alerte>
      <div className="actions">
        <Link className="bouton" to={proprietaire.id ? `/espace-pro/proprietaires/${proprietaire.id}` : '/espace-pro/proprietaires'}>Annuler</Link>
        <button className="principal" disabled={envoi}>Enregistrer</button>
      </div>
    </form>
  )
}

export default ProprietaireFormulaire
