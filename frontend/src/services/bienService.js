import { api, parametres } from './api'

export const bienService = {
  rechercher: (filtres) => api.get(`/biens${parametres(filtres)}`),
  repartition: () => api.get('/biens/repartition'),
  consulter: (id) => api.get(`/biens/${id}`),
  creer: (bien) => api.post('/biens', bien),
  modifier: (id, bien) => api.put(`/biens/${id}`, bien),
  changerStatut: (id, statut) => api.patch(`/biens/${id}/statut`, { statut }),
  ajouterPhoto: (id, url) => api.post(`/biens/${id}/photos`, { url }),
  envoyerPhoto: (id, fichier) => {
    const formulaire = new FormData()
    formulaire.append('fichier', fichier)
    return api.post(`/biens/${id}/photos/fichier`, formulaire)
  },
  retirerPhoto: (id, url) => api.delete(`/biens/${id}/photos${parametres({ url })}`),
  supprimer: (id) => api.delete(`/biens/${id}`),
}
