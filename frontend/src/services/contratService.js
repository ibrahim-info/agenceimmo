import { api, parametres } from './api'

export const contratService = {
  rechercher: (filtres) => api.get(`/contrats${parametres(filtres)}`),
  references: () => api.get('/contrats/references'),
  consulter: (id) => api.get(`/contrats/${id}`),
  creer: (contrat) => api.post('/contrats', contrat),
  modifier: (id, contrat) => api.put(`/contrats/${id}`, contrat),
  changerStatut: (id, statut) => api.patch(`/contrats/${id}/statut`, { statut }),
  supprimer: (id) => api.delete(`/contrats/${id}`),
}
