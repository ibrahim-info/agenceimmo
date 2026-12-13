import { Link, useParams } from 'react-router'
import Alerte from '../../components/Alerte'
import BadgeContrat from '../../components/BadgeContrat'
import ConditionsContrat from '../../components/ConditionsContrat'
import Echeancier from '../../components/Echeancier'
import SituationVente from '../../components/SituationVente'
import { contratService } from '../../services/contratService'
import { paiementService } from '../../services/paiementService'
import { useChargement } from '../../utils/useChargement'

// Détail d'un contrat du client connecté, en lecture seule, avec la situation de ses loyers
function MonContrat() {
  const { id } = useParams()
  const { donnees: contrat, erreur } = useChargement(() => contratService.monContrat(id), [id])
  const location = contrat?.type === 'LOCATION'
  const { donnees: echeancier, erreur: erreurEcheancier } = useChargement(
    async () => (location ? contratService.monEcheancier(id) : null), [id, location])
  const { donnees: situationVente, erreur: erreurVente } = useChargement(
    async () => (contrat && !location ? paiementService.maSituationVente(id) : null), [id, contrat, location])

  const lienRecu = (paiement) => `/mon-espace/paiements/${paiement.id}/recu`

  if (erreur) return <Alerte>{erreur.message}</Alerte>
  if (!contrat) return <p>Chargement…</p>

  return (
    <>
      <Link to="/mon-espace/contrats">Retour à mes contrats</Link>
      <h1>Contrat de {location ? 'location' : 'vente'} {contrat.numero}</h1>
      <p className="sous-titre"><BadgeContrat statut={contrat.statut} /></p>

      <ConditionsContrat contrat={contrat} />

      {location && (
        <section>
          <h2>Mes loyers</h2>
          <Alerte>{erreurEcheancier?.message}</Alerte>
          {echeancier && <Echeancier echeancier={echeancier} lienRecu={lienRecu} />}
        </section>
      )}
      {contrat && !location && (
        <section>
          <h2>Paiement du prix</h2>
          <Alerte>{erreurVente?.message}</Alerte>
          {situationVente && <SituationVente situation={situationVente} lienRecu={lienRecu} />}
        </section>
      )}
    </>
  )
}

export default MonContrat
