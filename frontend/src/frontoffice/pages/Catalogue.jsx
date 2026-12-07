import Alerte from '../../components/Alerte'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { catalogueService } from '../../services/catalogueService'
import { TYPES_BIEN, TYPES_OFFRE } from '../../utils/format'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'
import CartesBiens from '../components/CartesBiens'

function Catalogue() {
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur } = useChargement(() => catalogueService.rechercher({ size: 12, ...filtres }), [cle])
  const { donnees: villes } = useChargement(catalogueService.villes, [])
  const filtre = (nom) => ({ value: filtres[nom] ?? '', onChange: (e) => modifier(nom, e.target.value) })

  return (
    <>
      <h1>Nos biens</h1>
      <div className="filtres" role="search">
        <Champ label="Offre" vide="Vente ou location" options={TYPES_OFFRE} {...filtre('offre')} />
        <Champ label="Type de bien" vide="Tous" options={TYPES_BIEN} {...filtre('type')} />
        <Champ label="Ville" vide="Toutes" options={Object.fromEntries((villes ?? []).map((v) => [v, v]))} {...filtre('ville')} />
        <Champ label="Pièces" type="number" min="0" {...filtre('pieces')} />
        <Champ label="Prix min. (TND)" type="number" min="0" {...filtre('prixMin')} />
        <Champ label="Prix max. (TND)" type="number" min="0" {...filtre('prixMax')} />
        <Champ label="Surface min. (m²)" type="number" min="0" {...filtre('surfaceMin')} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucun bien ne correspond à votre recherche.</p>}
      {donnees && <CartesBiens biens={donnees.content} />}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default Catalogue
