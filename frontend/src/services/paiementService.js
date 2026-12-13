import { api, parametres, telecharger } from './api'
import { aujourdhui } from '../utils/format'

export const paiementService = {
  // Back-office : échéances de loyer
  echeances: (filtres) => api.get(`/paiements${parametres(filtres)}`),
  impayes: (filtres) => api.get(`/paiements/impayes${parametres(filtres)}`),
  prochaines: (filtres) => api.get(`/paiements/prochaines${parametres(filtres)}`),
  echeance: (id) => api.get(`/paiements/${id}`),
  encaisser: (echeanceId, paiement) => api.post(`/paiements/${echeanceId}/encaissements`, paiement),
  statistiques: (du, au) => api.get(`/paiements/statistiques${parametres({ du, au })}`),

  // Back-office : paiements reçus (loyers et ventes)
  journal: (filtres) => api.get(`/paiements/journal${parametres(filtres)}`),
  exporter: (filtres) => telecharger(`/paiements/journal/export${parametres(filtres)}`, `paiements-${aujourdhui()}.csv`),
  recu: (id) => api.get(`/encaissements/${id}/recu`),
  corriger: (id, correction) => api.put(`/encaissements/${id}`, correction),

  // Back-office : paiements du prix d'une vente
  situationVente: (contratId) => api.get(`/contrats/${contratId}/paiements-vente`),
  encaisserVente: (contratId, paiement) => api.post(`/contrats/${contratId}/paiements-vente`, paiement),

  // Espace client
  mesPaiements: (page) => api.get(`/mon-espace/paiements${parametres({ page })}`),
  monRecu: (id) => api.get(`/mon-espace/paiements/${id}/recu`),
  maSituationVente: (contratId) => api.get(`/mon-espace/contrats/${contratId}/paiements-vente`),
}
