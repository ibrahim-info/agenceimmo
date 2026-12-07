import { useCallback, useEffect, useState } from 'react'

// Charge des données et les recharge quand une dépendance change.
// Les données précédentes restent affichées pendant le rechargement.
export function useChargement(charger, dependances) {
  const [etat, setEtat] = useState({ donnees: null, erreur: null })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let actuel = true // ignore la réponse d'une requête dépassée
    charger().then(
      (donnees) => actuel && setEtat({ donnees, erreur: null }),
      (erreur) => actuel && setEtat({ donnees: null, erreur }),
    )
    return () => {
      actuel = false
    }
  }, [...dependances, version])

  const recharger = useCallback(() => setVersion((v) => v + 1), [])
  const remplacer = useCallback((donnees) => setEtat({ donnees, erreur: null }), [])
  return { ...etat, recharger, remplacer }
}
