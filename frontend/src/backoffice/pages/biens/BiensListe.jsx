import { Link, useLocation } from 'react-router'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import Pagination from '../../../components/Pagination'
import TableauBiens from '../../../components/TableauBiens'
import { bienService } from '../../../services/bienService'
import { STATUTS, TYPES_BIEN, TYPES_OFFRE } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

function BiensListe() {
  const message = useLocation().state?.message
  const { utilisateur } = useAuth()
  const { filtres, cle, modifier, effacer } = useFiltres()
  const { donnees, erreur } = useChargement(() => bienService.rechercher(filtres), [cle])
  const { donnees: repartition } = useChargement(bienService.repartition, [])

  const villes = Object.fromEntries((repartition?.parVille ?? []).map(({ ville }) => [ville, ville]))
  const total = (statut) => repartition?.parStatut.find((r) => r.statut === statut)?.total ?? 0
  const filtre = (nom) => ({ value: filtres[nom] ?? '', onChange: (e) => modifier(nom, e.target.value) })

  return (
    <>
      <div className="entete">
        <h1>Biens immobiliers</h1>
        {!lectureSeule(utilisateur) && <Link className="bouton principal" to="/espace-pro/biens/nouveau">Ajouter un bien</Link>}
      </div>
      <Alerte type="succes">{message}</Alerte>

      {repartition && (
        <dl className="repartition">
          {Object.entries(STATUTS).map(([statut, libelle]) => (
            <div key={statut}><dt>{libelle}</dt><dd>{total(statut)}</dd></div>
          ))}
        </dl>
      )}

      <div className="filtres" role="search">
        <Champ label="Ville" vide="Toutes" options={villes} {...filtre('ville')} />
        <Champ label="Type de bien" vide="Tous" options={TYPES_BIEN} {...filtre('type')} />
        <Champ label="Offre" vide="Toutes" options={TYPES_OFFRE} {...filtre('offre')} />
        <Champ label="Statut" vide="Tous" options={STATUTS} {...filtre('statut')} />
        <Champ label="Prix min. (TND)" type="number" min="0" {...filtre('prixMin')} />
        <Champ label="Prix max. (TND)" type="number" min="0" {...filtre('prixMax')} />
        <Champ label="Surface min. (m²)" type="number" min="0" {...filtre('surfaceMin')} />
        <Champ label="Pièces" type="number" min="0" {...filtre('pieces')} />
        {cle && <button type="button" onClick={effacer}>Effacer les filtres</button>}
      </div>

      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees && (donnees.content.length > 0
        ? <TableauBiens biens={donnees.content} />
        : <p className="vide">{cle ? 'Aucun bien ne correspond à ces critères.' : 'Aucun bien enregistré pour le moment.'}</p>)}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default BiensListe
