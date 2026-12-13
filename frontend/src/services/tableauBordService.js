import { api } from './api'

export const tableauBordService = {
  // Indicateurs, répartitions et séries mensuelles des « mois » derniers mois
  consulter: (mois) => api.get(`/tableau-de-bord?mois=${mois}`),
}
