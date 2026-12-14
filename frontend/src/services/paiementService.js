import { api, parametres } from './api'

export const paiementService = {
  rechercher: (filtres) => api.get(`/paiements${parametres(filtres)}`),
  consulter: (id) => api.get(`/paiements/${id}`),
  creer: (paiement) => api.post('/paiements', paiement),
  modifier: (id, paiement) => api.put(`/paiements/${id}`, paiement),
  changerStatut: (id, statut, modePaiement = null) =>
    api.patch(`/paiements/${id}/statut`, { statut, modePaiement }),
  supprimer: (id) => api.delete(`/paiements/${id}`),
}
