import { api, parametres } from './api'

export const catalogueService = {
  rechercher: (filtres) => api.get(`/catalogue${parametres(filtres)}`),
  villes: () => api.get('/catalogue/villes'),
  consulter: (id) => api.get(`/catalogue/${id}`),
}
