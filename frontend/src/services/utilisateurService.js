import { api, parametres } from './api'

export const utilisateurService = {
  rechercher: (filtres) => api.get(`/utilisateurs${parametres(filtres)}`),
  clients: (filtres) => api.get(`/clients${parametres(filtres)}`),
  client: (id) => api.get(`/clients/${id}`),
  creerClient: (client) => api.post('/clients', client),
  modifierClient: (id, client) => api.put(`/clients/${id}`, client),
  supprimerClient: (id) => api.delete(`/clients/${id}`),
  creer: (compte) => api.post('/utilisateurs', compte),
  modifier: (id, compte) => api.put(`/utilisateurs/${id}`, compte),
  activer: (id) => api.patch(`/utilisateurs/${id}/activation`),
  desactiver: (id) => api.patch(`/utilisateurs/${id}/desactivation`),
  reinitialiserMotDePasse: (id) => api.patch(`/utilisateurs/${id}/reinitialisation-mot-de-passe`),
  // Profil de l'utilisateur connecté, quel que soit son rôle
  monProfil: () => api.get('/profil'),
  modifierMonProfil: (profil) => api.put('/profil', profil),
  changerMonMotDePasse: (motsDePasse) => api.put('/profil/mot-de-passe', motsDePasse),
}
