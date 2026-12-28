import { api, parametres } from './api'

export const actualiteService = {
  // Page d'accueil : actualités publiées et événements non passés
  enLigne: () => api.get('/catalogue/actualites'),
  // Espace pro
  lister: (filtres) => api.get(`/actualites${parametres(filtres)}`),
  consulter: (id) => api.get(`/actualites/${id}`),
  creer: (actualite) => api.post('/actualites', actualite),
  modifier: (id, actualite) => api.put(`/actualites/${id}`, actualite),
  supprimer: (id) => api.delete(`/actualites/${id}`),
}
