import { Link, useLocation } from 'react-router'
import Alerte from '../../components/Alerte'
import { bienService } from '../../services/bienService'
import { STATUTS } from '../../utils/format'
import { useChargement } from '../../utils/useChargement'

function Dashboard() {
  const refus = useLocation().state?.refus
  const { donnees, erreur } = useChargement(bienService.repartition, [])
  const total = (statut) => donnees.parStatut.find((r) => r.statut === statut)?.total ?? 0

  return (
    <>
      <h1>Tableau de bord</h1>
      <Alerte>{refus ?? erreur?.message}</Alerte>
      {donnees && (
        <>
          <section>
            <h2>Biens par statut</h2>
            <dl className="details">
              {Object.entries(STATUTS).map(([statut, libelle]) => (
                <div key={statut}>
                  <dt><Link to={`/espace-pro/biens?statut=${statut}`}>{libelle}</Link></dt>
                  <dd className="prix">{total(statut)}</dd>
                </div>
              ))}
            </dl>
          </section>
          <section>
            <h2>Biens par ville</h2>
            {donnees.parVille.length === 0 && <p className="vide">Aucun bien enregistré pour le moment.</p>}
            <dl className="details">
              {donnees.parVille.map(({ ville, total: nombre }) => (
                <div key={ville}><dt>{ville}</dt><dd className="prix">{nombre}</dd></div>
              ))}
            </dl>
          </section>
        </>
      )}
    </>
  )
}

export default Dashboard
