import { Link, useLocation, useSearchParams } from 'react-router'
import Alerte from '../../components/Alerte'
import Icone from '../../components/Icone'
import { useAuth } from '../../contexts/AuthContext'
import { tableauBordService } from '../../services/tableauBordService'
import { aujourdhui, date, STATUTS, STATUTS_VISITE, TYPES_OFFRE } from '../../utils/format'
import { useChargement } from '../../utils/useChargement'
import CartesVilles from '../components/CartesVilles'
import CarteGraphique from '../components/CarteGraphique'
import Indicateur from '../components/Indicateur'
import {
  Anneau, BarrePartagee, BarresHorizontales, ColonnesEmpilees, Courbe, DonneesTableau, pointsMensuels,
} from '../components/Graphiques'

// Couleurs des séries : palette catégorielle vérifiée (daltonisme, contraste), toujours dans cet ordre
const CATEGORIES = ['#257de0', '#f47230', '#00b894', '#f2a600', '#ee7fac']
const couleurs = (cles) => Object.fromEntries(cles.map((c, i) => [c, CATEGORIES[i]]))
const COULEURS_STATUT = couleurs(Object.keys(STATUTS))
const COULEURS_VISITE = couleurs(Object.keys(STATUTS_VISITE))
// Une seule série, ou vente / location : couleurs de la marque SweetSpace
const ACCENT = '#07a9e4'
const COULEURS_OFFRE = { VENTE: '#194776', LOCATION: ACCENT }

const PERIODES = [3, 6, 12, 24]

function Squelette() {
  return (
    <div aria-busy="true" aria-label="Chargement du tableau de bord">
      <ul className="indicateurs">{[1, 2, 3, 4, 5].map((i) => <li key={i} className="squelette indicateur-squelette" />)}</ul>
      <div className="grille-graph">{[1, 2, 3, 4].map((i) => <div key={i} className="squelette graph-squelette" />)}</div>
    </div>
  )
}

function Dashboard() {
  const refus = useLocation().state?.refus
  const { utilisateur } = useAuth()
  const [params, setParams] = useSearchParams()
  const mois = PERIODES.includes(Number(params.get('mois'))) ? Number(params.get('mois')) : 12
  const { donnees, erreur, recharger } = useChargement(() => tableauBordService.consulter(mois), [mois])
  // Les données précédentes restent affichées pendant le rechargement d'une autre période
  const actualisation = donnees && donnees.annoncesParMois.length !== mois

  const choisirPeriode = (valeur) => setParams(valeur === 12 ? {} : { mois: valeur }, { replace: true })

  return (
    <div className="tableau-bord">
      <header className="tb-entete">
        <div>
          <p className="ss-surtitre">Espace professionnel</p>
          <h1>Bonjour {utilisateur.prenom}</h1>
          <p className="tb-date">
            {new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}
          </p>
        </div>
      </header>

      <Alerte>{refus}</Alerte>
      {erreur && (
        <div className="alerte alerte-erreur tb-erreur" role="alert">
          <span>Le tableau de bord n'a pas pu être chargé : {erreur.message}</span>
          <button type="button" onClick={recharger}>Réessayer</button>
        </div>
      )}
      {!donnees && !erreur && <Squelette />}

      {donnees && <Contenu donnees={donnees} mois={mois} actualisation={actualisation} choisirPeriode={choisirPeriode} />}
    </div>
  )
}

function Contenu({ donnees, mois, actualisation, choisirPeriode }) {
  const { indicateurs } = donnees
  const nombre = (liste, cle, valeur) => liste.find((l) => l[cle] === valeur)?.total ?? 0

  const partsStatut = Object.entries(STATUTS).map(([statut, libelle]) => ({
    cle: statut, libelle, valeur: nombre(donnees.parStatut, 'statut', statut), couleur: COULEURS_STATUT[statut],
    lien: `/espace-pro/biens?statut=${statut}`,
  }))
  const partsOffre = Object.entries(TYPES_OFFRE).map(([offre, libelle]) => ({
    cle: offre, libelle, valeur: nombre(donnees.parOffre, 'offre', offre), couleur: COULEURS_OFFRE[offre],
    lien: `/espace-pro/biens?offre=${offre}`,
  }))
  const lignesVilles = donnees.parVille.map(({ ville, total }) => ({
    cle: ville, libelle: ville, valeur: total, lien: `/espace-pro/biens?ville=${encodeURIComponent(ville)}`,
  }))
  const annonces = pointsMensuels(donnees.annoncesParMois, (m) => ({ valeur: m.total }))
  const visites = pointsMensuels(donnees.visitesParMois, (m) => ({ valeurs: m.parStatut }))
  const seriesVisites = Object.entries(STATUTS_VISITE).map(([cle, libelle]) => ({ cle, libelle, couleur: COULEURS_VISITE[cle] }))
  const totalAnnonces = annonces.reduce((s, p) => s + p.valeur, 0)
  const totalVisites = donnees.visitesParMois.reduce((s, m) => s + Object.values(m.parStatut).reduce((a, b) => a + b, 0), 0)
  const aucunBien = indicateurs.biens === 0
  const periode = `du ${date(donnees.du)} au ${date(donnees.au)}`

  return (
    <>
      <ul className="indicateurs">
        <Indicateur icone="maison" valeur={indicateurs.biens} libelle="Biens au total" lien="/espace-pro/biens" />
        <Indicateur icone="coche" valeur={indicateurs.biensDisponibles} libelle="Biens disponibles"
          detail={indicateurs.biens ? `${Math.round((indicateurs.biensDisponibles / indicateurs.biens) * 100)} % du parc` : null}
          lien="/espace-pro/biens?statut=DISPONIBLE" />
        <Indicateur icone="calendrier" valeur={indicateurs.visitesProgrammees} libelle="Visites programmées" detail="à venir"
          lien={`/espace-pro/visites?statut=PLANIFIEE&du=${aujourdhui()}`} />
        <Indicateur icone="document" valeur={indicateurs.contratsActifs} libelle="Contrats actifs"
          lien="/espace-pro/contrats?statut=ACTIF" />
        <Indicateur icone="groupe" valeur={indicateurs.clients} libelle="Clients inscrits" lien="/espace-pro/clients" />
      </ul>

      <h2 className="tb-titre">Parc immobilier</h2>
      <div className="grille-graph">
        <CarteGraphique titre="Biens par statut" sousTitre="Cliquez sur un statut pour voir les biens concernés">
          {aucunBien ? <p className="vide">Aucun bien enregistré pour le moment.</p> : (
            <>
              <Anneau parts={partsStatut} unite="biens" />
              <DonneesTableau colonnes={['Statut', 'Biens']} lignes={partsStatut.map((p) => [p.libelle, p.valeur])} />
            </>
          )}
        </CarteGraphique>
        <CarteGraphique titre="Vente ou location" sousTitre="Répartition des biens selon le type d'offre">
          {aucunBien ? <p className="vide">Aucun bien enregistré pour le moment.</p> : (
            <>
              <BarrePartagee parts={partsOffre} />
              <DonneesTableau colonnes={['Offre', 'Biens']} lignes={partsOffre.map((p) => [p.libelle, p.valeur])} />
            </>
          )}
          <h3 className="tb-sous-titre">Biens par ville</h3>
          {lignesVilles.length === 0 ? <p className="vide">Aucune ville pour le moment.</p> : (
            <BarresHorizontales lignes={lignesVilles} couleur={ACCENT} />
          )}
        </CarteGraphique>
      </div>

      <div className="tb-activite">
        <div>
          <h2 className="tb-titre">Activité</h2>
          <p className="tb-periode">{periode}{actualisation && <span className="tb-actualisation"> · actualisation…</span>}</p>
        </div>
        <div className="periodes" role="group" aria-label="Période des graphiques d'activité">
          {PERIODES.map((p) => (
            <button key={p} type="button" aria-pressed={p === mois} onClick={() => choisirPeriode(p)}>{p} mois</button>
          ))}
        </div>
      </div>
      <div className={`grille-graph${actualisation ? ' tb-attente' : ''}`}>
        <CarteGraphique titre="Annonces mises en ligne" sousTitre={`${totalAnnonces} bien${totalAnnonces > 1 ? 's' : ''} mis en ligne sur la période`}
          action={<Link className="ss-voir-plus" to="/espace-pro/biens">Voir les biens <Icone nom="fleche" /></Link>}>
          <Courbe points={annonces} couleur={ACCENT} formater={(v) => `${v} annonce${v > 1 ? 's' : ''}`}
            description={`Annonces mises en ligne par mois, ${periode}`} />
          <DonneesTableau colonnes={['Mois', 'Annonces']} lignes={annonces.map((p) => [p.etiquetteLongue, p.valeur])} />
        </CarteGraphique>
        <CarteGraphique titre="Visites par mois" sousTitre={totalVisites
          ? `${totalVisites} visite${totalVisites > 1 ? 's' : ''} sur la période`
          : 'Aucune visite sur la période'}
          action={<Link className="ss-voir-plus" to="/espace-pro/visites">Voir les visites <Icone nom="fleche" /></Link>}>
          <ColonnesEmpilees points={visites} series={seriesVisites} description={`Visites par mois et par statut, ${periode}`} />
          <DonneesTableau colonnes={['Mois', ...seriesVisites.map((s) => s.libelle)]}
            lignes={visites.map((p) => [p.etiquetteLongue, ...seriesVisites.map((s) => p.valeurs[s.cle] ?? 0)])} />
        </CarteGraphique>
      </div>

      <div className="tb-activite">
        <h2 className="tb-titre">Biens par ville</h2>
      </div>
      {donnees.parVille.length === 0
        ? <p className="vide">Aucun bien enregistré pour le moment.</p>
        : <CartesVilles villes={donnees.parVille} />}
    </>
  )
}

export default Dashboard
