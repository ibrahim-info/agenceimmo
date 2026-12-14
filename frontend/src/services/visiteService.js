import { api, parametres } from './api'

export const visiteService = {
  rechercher: (filtres) => api.get(`/visites${parametres(filtres)}`),
  agenda: () => api.get('/visites/agenda'),
  consulter: (id) => api.get(`/visites/${id}`),
  planningAgent: (agentId, debut, fin) =>
    api.get(`/visites/planning${parametres({ agentId, debut, fin })}`),
  planningBien: (bienId) => api.get(`/visites/bien/${bienId}`),
  statistiques: (debut, fin) => api.get(`/visites/statistiques${parametres({ debut, fin })}`),
  planifier: (visite) => api.post('/visites', visite),
  reprogrammer: (id, visite) => api.put(`/visites/${id}`, visite),
  cloturer: (id, details) => api.patch(`/visites/${id}/cloture`, details),
  annuler: (id, motif) => api.patch(`/visites/${id}/annulation`, { motif }),
  modifierCommentaire: (id, commentaire) =>
    api.patch(`/visites/${id}/commentaire`, { commentaire }),
  supprimer: (id) => api.delete(`/visites/${id}`),
}
