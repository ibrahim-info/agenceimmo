import { useState } from 'react'
import Champ from './Champ'
import { proprietaireService } from '../services/proprietaireService'
import { useChargement } from '../utils/useChargement'

// Choix d'un propriétaire actif, avec recherche. « actuel » reste toujours proposé.
function SelecteurProprietaire({ value, actuel, erreur, onChange }) {
  const [texte, setTexte] = useState('')
  const [choisi, setChoisi] = useState(actuel)
  const { donnees, erreur: erreurChargement } = useChargement(
    () => proprietaireService.rechercher({ q: texte, actif: true, size: 50 }), [texte])

  const proposes = [...(donnees?.content ?? [])]
  for (const p of [choisi, actuel]) {
    if (p && !proposes.some((autre) => autre.id === p.id)) proposes.unshift(p)
  }

  function choisir(e) {
    setChoisi(proposes.find((p) => String(p.id) === e.target.value))
    onChange(e)
  }

  return (
    <>
      <Champ label="Rechercher un propriétaire" type="search" value={texte} placeholder="Nom, prénom ou raison sociale"
        onChange={(e) => setTexte(e.target.value)} />
      <Champ label="Propriétaire" name="proprietaireId" required value={value} onChange={choisir}
        vide="Choisir un propriétaire" erreur={erreur ?? erreurChargement?.message}
        options={Object.fromEntries(proposes.map((p) => [p.id, p.nomComplet]))} />
    </>
  )
}

export default SelecteurProprietaire
