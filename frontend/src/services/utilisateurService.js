import { api, parametres } from './api'

export const utilisateurService = {
  rechercher: (filtres) => api.get(`/utilisateurs${parametres(filtres)}`),
  creer: (compte) => api.post('/utilisateurs', compte),
  modifier: (id, compte) => api.put(`/utilisateurs/${id}`, compte),
  activer: (id) => api.patch(`/utilisateurs/${id}/activation`),
  desactiver: (id) => api.patch(`/utilisateurs/${id}/desactivation`),
  monProfil: () => api.get('/mon-espace/profil'),
  modifierMonProfil: (profil) => api.put('/mon-espace/profil', profil),
}
