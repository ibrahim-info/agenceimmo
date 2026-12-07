import { Link, useNavigate } from 'react-router'
import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import { catalogueService } from '../../services/catalogueService'
import { parametres } from '../../services/api'
import { TYPES_BIEN, TYPES_OFFRE } from '../../utils/format'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import CartesBiens from '../components/CartesBiens'

function Home() {
  const naviguer = useNavigate()
  const { donnees, erreur } = useChargement(() => catalogueService.rechercher({ size: 6 }), [])
  const { donnees: villes } = useChargement(catalogueService.villes, [])

  function rechercher(e) {
    e.preventDefault()
    naviguer(`/biens${parametres(lireFormulaire(e.target))}`)
  }

  return (
    <>
      <div className="accueil">
        <h1>Trouvez le bien qui vous correspond</h1>
        <form className="ligne" onSubmit={rechercher} role="search">
          <Champ label="Vous cherchez" name="offre" vide="Vente ou location" options={TYPES_OFFRE} />
          <Champ label="Type de bien" name="type" vide="Tous" options={TYPES_BIEN} />
          <Champ label="Ville" name="ville" vide="Toutes" options={Object.fromEntries((villes ?? []).map((v) => [v, v]))} />
          <button className="principal">Rechercher</button>
        </form>
      </div>
      <div className="entete">
        <h2>Derniers biens en ligne</h2>
        <Link to="/biens">Voir tous les biens</Link>
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {donnees?.content.length === 0 && <p className="vide">Aucun bien disponible pour le moment.</p>}
      {donnees && <CartesBiens biens={donnees.content} />}
    </>
  )
}

export default Home
