import { api, parametres } from './api'

export const contratService = {
  // Back-office (agents et administrateurs)
  rechercher: (filtres) => api.get(`/contrats${parametres(filtres)}`),
  consulter: (id) => api.get(`/contrats/${id}`),
  creer: (contrat) => api.post('/contrats', contrat),
  modifier: (id, contrat) => api.put(`/contrats/${id}`, contrat),
  activer: (id, dateSignature) => api.patch(`/contrats/${id}/activation`, { dateSignature }),
  terminer: (id, dateTransfert) => api.patch(`/contrats/${id}/terminaison`, { dateTransfert }),
  resilier: (id, resiliation) => api.patch(`/contrats/${id}/resiliation`, resiliation),
  supprimer: (id) => api.delete(`/contrats/${id}`),
  echeancier: (id) => api.get(`/contrats/${id}/echeances`),

  // Espace client
  mesContrats: (page) => api.get(`/mon-espace/contrats${parametres({ page })}`),
  monContrat: (id) => api.get(`/mon-espace/contrats/${id}`),
  monEcheancier: (id) => api.get(`/mon-espace/contrats/${id}/echeances`),
}
