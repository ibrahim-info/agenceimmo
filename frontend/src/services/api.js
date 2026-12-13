// Point d'accès unique à l'API. L'URL peut être changée avec la variable VITE_API_URL.
const URL_API = import.meta.env.VITE_API_URL ?? 'http://localhost:8081/api'

export class ErreurApi extends Error {
  constructor(message, status, champs = {}) {
    super(message)
    this.status = status
    this.champs = champs // erreurs de validation : { nomDuChamp: message }
  }
}

// Appelé quand le serveur ne reconnaît plus la session (expirée, compte désactivé...)
let sessionPerdue = () => {}
export const surSessionPerdue = (action) => { sessionPerdue = action }

// Jeton anti-CSRF déposé par le backend, à renvoyer dans un en-tête
const jetonCsrf = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1] ?? ''

async function appeler(methode, chemin, corps) {
  // Un FormData (envoi de fichier) part tel quel : le navigateur fixe lui-même son Content-Type
  const formulaire = corps instanceof FormData
  let reponse
  try {
    reponse = await fetch(URL_API + chemin, {
      method: methode,
      credentials: 'include', // envoie le cookie de session
      headers: {
        ...(corps && !formulaire && { 'Content-Type': 'application/json' }),
        ...(methode !== 'GET' && { 'X-XSRF-TOKEN': decodeURIComponent(jetonCsrf()) }),
      },
      body: corps && !formulaire ? JSON.stringify(corps) : corps,
    })
  } catch {
    throw new ErreurApi('Le serveur est injoignable. Vérifiez que le backend est démarré.', 0)
  }
  if (reponse.status === 204) return null

  const donnees = await reponse.json().catch(() => null)
  if (!reponse.ok) {
    if (reponse.status === 401) sessionPerdue()
    throw new ErreurApi(donnees?.message ?? `Erreur ${reponse.status}`, reponse.status, donnees?.fieldErrors)
  }
  return donnees
}

// Téléchargement d'un fichier produit par l'API (export CSV), avec la session de l'utilisateur
export async function telecharger(chemin, nomFichier) {
  let reponse
  try {
    reponse = await fetch(URL_API + chemin, { credentials: 'include' })
  } catch {
    throw new ErreurApi('Le serveur est injoignable. Vérifiez que le backend est démarré.', 0)
  }
  if (!reponse.ok) {
    const donnees = await reponse.json().catch(() => null)
    if (reponse.status === 401) sessionPerdue()
    throw new ErreurApi(donnees?.message ?? `Erreur ${reponse.status}`, reponse.status, donnees?.fieldErrors)
  }
  const lien = document.createElement('a')
  lien.href = URL.createObjectURL(await reponse.blob())
  lien.download = nomFichier
  lien.click()
  URL.revokeObjectURL(lien.href)
}

// Adresse affichable d'une photo : celles envoyées depuis un ordinateur sont servies par le backend (/api/photos/…)
export const urlPhoto = (url) => new URL(url, URL_API).href

// Construit « ?a=1&b=2 » en ignorant les valeurs vides
export function parametres(valeurs) {
  const remplis = Object.entries(valeurs).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  return remplis.length ? `?${new URLSearchParams(remplis)}` : ''
}

export const api = {
  get: (chemin) => appeler('GET', chemin),
  post: (chemin, corps) => appeler('POST', chemin, corps),
  put: (chemin, corps) => appeler('PUT', chemin, corps),
  patch: (chemin, corps) => appeler('PATCH', chemin, corps),
  delete: (chemin) => appeler('DELETE', chemin),
}
