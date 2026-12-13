import { useState } from 'react'
import Champ from './Champ'
import { utilisateurService } from '../services/utilisateurService'
import { useChargement } from '../utils/useChargement'

// Choix d'un client actif, avec recherche par nom ou email. « actuel » reste toujours proposé.
function SelecteurClient({ value, actuel, erreur, onChange }) {
  const [texte, setTexte] = useState('')
  const { donnees, erreur: erreurChargement } = useChargement(
    () => utilisateurService.clients({ q: texte, size: 50 }), [texte])

  const proposes = (donnees?.content ?? []).filter((c) => c.actif)
    .map((c) => ({ id: c.id, libelle: `${c.prenom} ${c.nom} (${c.email})` }))
  if (actuel && !proposes.some((c) => c.id === actuel.id)) {
    proposes.unshift({ id: actuel.id, libelle: `${actuel.nomComplet} (${actuel.email})` })
  }

  return (
    <>
      <Champ label="Rechercher un client" type="search" value={texte} placeholder="Nom, prénom ou email"
        onChange={(e) => setTexte(e.target.value)} />
      <Champ label="Client" name="clientId" required value={value} onChange={onChange} vide="Choisir un client"
        erreur={erreur ?? erreurChargement?.message}
        options={Object.fromEntries(proposes.map((c) => [c.id, c.libelle]))} />
    </>
  )
}

export default SelecteurClient
