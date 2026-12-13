import { api, parametres } from './api'

export const visiteService = {
  // Back-office (agents et administrateurs)
  rechercher: (filtres) => api.get(`/visites${parametres(filtres)}`),
  consulter: (id) => api.get(`/visites/${id}`),
  duBien: (bienId) => api.get(`/visites/bien/${bienId}`),
  agenda: () => api.get('/visites/agenda'),
  planifier: (visite) => api.post('/visites', visite),
  reprogrammer: (id, visite) => api.put(`/visites/${id}`, visite),
  confirmer: (id, confirmation) => api.patch(`/visites/${id}/confirmation`, confirmation),
  refuser: (id, motif) => api.patch(`/visites/${id}/refus`, { motif }),
  cloturer: (id, cloture) => api.patch(`/visites/${id}/cloture`, cloture),
  annuler: (id, motif) => api.patch(`/visites/${id}/annulation`, { motif }),
  commenter: (id, commentaire) => api.patch(`/visites/${id}/commentaire`, { commentaire }),
  supprimer: (id) => api.delete(`/visites/${id}`),

  // Espace client
  mesVisites: (page) => api.get(`/mon-espace/visites${parametres({ page })}`),
  maVisite: (id) => api.get(`/mon-espace/visites/${id}`),
  demander: (demande) => api.post('/mon-espace/visites', demande),
  modifierDemande: (id, demande) => api.put(`/mon-espace/visites/${id}`, demande),
  annulerMaVisite: (id, motif) => api.patch(`/mon-espace/visites/${id}/annulation`, { motif }),
}
