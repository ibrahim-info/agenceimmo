import { api, parametres } from './api'

export const proprietaireService = {
  rechercher: (filtres) => api.get(`/proprietaires${parametres(filtres)}`),
  classement: (page) => api.get(`/proprietaires/classement${parametres({ page })}`),
  consulter: (id) => api.get(`/proprietaires/${id}`),
  biens: (id, page) => api.get(`/proprietaires/${id}/biens${parametres({ page })}`),
  creer: (proprietaire) => api.post('/proprietaires', proprietaire),
  modifier: (id, proprietaire) => api.put(`/proprietaires/${id}`, proprietaire),
  activer: (id) => api.patch(`/proprietaires/${id}/activation`),
  desactiver: (id) => api.patch(`/proprietaires/${id}/desactivation`),
  supprimer: (id) => api.delete(`/proprietaires/${id}`),
}
