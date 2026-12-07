import { api } from './api'

export const authService = {
  moi: () => api.get('/auth/moi'), // null pour un visiteur
  // espace : « client » ou « pro »
  connecter: (espace, identifiants) => api.post(`/auth/${espace}/login`, identifiants),
  inscrire: (client) => api.post('/auth/client/inscription', client),
  deconnecter: () => api.post('/auth/logout'),
}
