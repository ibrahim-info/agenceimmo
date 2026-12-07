import { useSearchParams } from 'react-router'

// Filtres et page d'une liste, conservés dans l'URL (retour arrière et liens partageables).
export function useFiltres() {
  const [params, setParams] = useSearchParams()

  function modifier(nom, valeur) {
    setParams((precedents) => {
      const suivants = new URLSearchParams(precedents)
      if (nom !== 'page') suivants.delete('page')
      if (valeur === '' || valeur === 0) suivants.delete(nom)
      else suivants.set(nom, valeur)
      return suivants
    }, { replace: nom !== 'page' })
  }

  return {
    filtres: Object.fromEntries(params),
    cle: params.toString(),
    modifier,
    effacer: () => setParams({}),
  }
}
