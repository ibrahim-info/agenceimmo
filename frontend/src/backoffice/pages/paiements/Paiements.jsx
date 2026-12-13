import { useState } from 'react'
import { Link } from 'react-router'
import Alerte from '../../../components/Alerte'
import Champ from '../../../components/Champ'
import Icone from '../../../components/Icone'
import Pagination from '../../../components/Pagination'
import TableauEcheances from '../../../components/TableauEcheances'
import { paiementService } from '../../../services/paiementService'
import { aujourdhui, date, debutAnnee, montant, nombre } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import CarteGraphique from '../../components/CarteGraphique'
import { Anneau, BarresHorizontales, ColonnesGroupees, Courbe, DonneesTableau, pointsMensuels } from '../../components/Graphiques'
import Indicateur from '../../components/Indicateur'

// Mêmes couleurs que le tableau de bord : loyers = location (cyan), ventes = vente (bleu marine)
const COULEURS = { loyers: '#07a9e4', ventes: '#194776' }
// États des échéances : couleurs d'état (réservées à cet usage), toujours accompagnées de leur libellé
const ETATS_ECHEANCE = [
  { cle: 'PAYE', libelle: 'Réglées', couleur: '#0aac23' },
  { cle: 'PARTIEL', libelle: 'Partielles (non échues)', couleur: '#fbb315' },
  { cle: 'EN_ATTENTE', libelle: 'En attente (non échues)', couleur: '#9aa6b2' },
  { cle: 'EN_RETARD', libelle: 'En retard', couleur: '#dc3c3d' },
]

const tnd = (valeur) => `${nombre(valeur)} TND`
const pourcentage = (taux) => `${String(taux).replace('.', ',')} %`
const compact = new Intl.NumberFormat('fr-FR', { notation: 'compact', maximumFractionDigits: 1 })
const axeMontant = (valeur) => compact.format(valeur)
const pluriel = (n, mot) => `${n} ${mot}${n > 1 ? 's' : ''}`

// Suivi des loyers et des paiements : indicateurs d'une période, graphiques, impayés, prochaines échéances
function Paiements() {
  const [periode, setPeriode] = useState({ du: debutAnnee(), au: aujourdhui() })
  const [pageImpayes, setPageImpayes] = useState(0)
  const { donnees: stats, erreur: erreurStats, recharger } = useChargement(
    () => paiementService.statistiques(periode.du, periode.au), [periode.du, periode.au])
  const { donnees: impayes, erreur: erreurImpayes } = useChargement(
    () => paiementService.impayes({ page: pageImpayes, size: 10 }), [pageImpayes])
  const { donnees: prochaines, erreur: erreurProchaines } = useChargement(
    () => paiementService.prochaines({ size: 50 }), [])

  const changer = (nom) => (e) => e.target.value && setPeriode({ ...periode, [nom]: e.target.value })
  // Les chiffres précédents restent affichés, estompés, pendant le calcul de la nouvelle période
  const actualisation = stats && (stats.du !== periode.du || stats.au !== periode.au)

  return (
    <div className="tableau-bord">
      <header className="tb-activite">
        <div className="tb-entete">
          <p className="ss-surtitre">Suivi financier</p>
          <h1>Paiements</h1>
        </div>
        <Link className="bouton principal" to="/espace-pro/paiements/journal">Journal des paiements et export</Link>
      </header>

      <div className="tb-filtre-periode">
        <div className="filtres" role="search">
          <Champ label="Du" type="date" value={periode.du} max={periode.au} onChange={changer('du')} />
          <Champ label="Au" type="date" value={periode.au} min={periode.du} onChange={changer('au')} />
        </div>
        <p className="tb-periode">
          Les loyers dus et le taux de recouvrement portent sur les échéances de la période ; les montants encaissés
          comptent les paiements reçus pendant la période.
          {actualisation && <span className="tb-actualisation"> Actualisation…</span>}
        </p>
      </div>

      {erreurStats && (
        <div className="alerte alerte-erreur tb-erreur" role="alert">
          <span>Les indicateurs n'ont pas pu être chargés : {erreurStats.message}</span>
          <button type="button" onClick={recharger}>Réessayer</button>
        </div>
      )}
      {!stats && !erreurStats && (
        <div aria-busy="true" aria-label="Chargement des indicateurs">
          <ul className="indicateurs">{[1, 2, 3, 4, 5, 6].map((i) => <li key={i} className="squelette indicateur-squelette" />)}</ul>
        </div>
      )}
      {stats && <Statistiques stats={stats} actualisation={actualisation} />}

      <CarteGraphique titre="Impayés et retards" className="tb-section" sousTitre="Échéances en retard ou partiellement réglées, les plus anciennes d'abord. Pour encaisser, ouvrez le contrat.">
        <span id="impayes" />
        <Alerte>{erreurImpayes?.message}</Alerte>
        {!impayes && !erreurImpayes && <p className="vide">Chargement…</p>}
        {impayes?.content.length === 0 && <p className="vide">Aucun impayé.</p>}
        {impayes?.content.length > 0 && <TableauEcheances echeances={impayes.content} />}
        {impayes && <Pagination resultat={impayes} onChange={setPageImpayes} />}
      </CarteGraphique>

      <CarteGraphique titre="Prochaines échéances (7 jours)" className="tb-section">
        <Alerte>{erreurProchaines?.message}</Alerte>
        {!prochaines && !erreurProchaines && <p className="vide">Chargement…</p>}
        {prochaines?.content.length === 0 && <p className="vide">Aucune échéance à encaisser dans les 7 prochains jours.</p>}
        {prochaines?.content.length > 0 && <TableauEcheances echeances={prochaines.content} />}
      </CarteGraphique>
    </div>
  )
}

function Statistiques({ stats, actualisation }) {
  const nombreEcheances = stats.echeancesParStatut.reduce((s, e) => s + e.nombre, 0)
  const periode = `du ${date(stats.du)} au ${date(stats.au)}`

  const encaissements = pointsMensuels(stats.parMois, (m) => ({ valeurs: { loyers: m.loyers, ventes: m.ventes } }))
  const seriesEncaissements = [
    { cle: 'loyers', libelle: 'Loyers encaissés', couleur: COULEURS.loyers },
    { cle: 'ventes', libelle: 'Ventes encaissées', couleur: COULEURS.ventes },
  ]
  const recouvrement = pointsMensuels(stats.recouvrementParMois, (m) => ({
    valeur: m.taux, detail: m.taux === null ? null : `${tnd(m.loyersPayes)} réglés sur ${tnd(m.loyersDus)} dus`,
  }))
  const partsEcheances = ETATS_ECHEANCE.map((etat) => {
    const ligne = stats.echeancesParStatut.find((e) => e.statut === etat.cle)
    return {
      ...etat, valeur: ligne?.nombre ?? 0, montantDu: ligne?.montantDu ?? 0, montantPaye: ligne?.montantPaye ?? 0,
      detail: ligne ? `${tnd(ligne.montantPaye)} réglés sur ${tnd(ligne.montantDu)} dus` : undefined,
    }
  })
  const proprietaires = stats.loyersParProprietaire.map((p) => ({
    cle: p.id, libelle: p.nomComplet, valeur: Number(p.montant), lien: `/espace-pro/proprietaires/${p.id}`,
  }))
  const aucunEncaissement = Number(stats.encaisseLoyers) + Number(stats.encaisseVentes) === 0

  return (
    <>
      <ul className="indicateurs indicateurs-financiers">
        <Indicateur icone="document" libelle="Loyers dus sur la période" valeur={nombre(stats.loyersDus)} unite="TND"
          detail={pluriel(nombreEcheances, 'échéance')} />
        <Indicateur icone="coche" libelle="Réglés" valeur={nombre(stats.loyersPayes)} unite="TND"
          detail="sur les loyers dus de la période" />
        <Indicateur icone="tendance" libelle="Taux de recouvrement"
          valeur={stats.tauxRecouvrement === null ? '-' : pourcentage(stats.tauxRecouvrement)}
          detail={stats.tauxRecouvrement === null ? 'aucune échéance sur la période' : 'réglé / dû'} />
        <Indicateur icone="paiement" libelle="Loyers encaissés" valeur={nombre(stats.encaisseLoyers)} unite="TND"
          detail="paiements reçus sur la période" lien={`/espace-pro/paiements/journal?type=LOCATION&du=${stats.du}&au=${stats.au}`} />
        <Indicateur icone="cle" libelle="Ventes encaissées" valeur={nombre(stats.encaisseVentes)} unite="TND"
          detail="paiements reçus sur la période" lien={`/espace-pro/paiements/journal?type=VENTE&du=${stats.du}&au=${stats.au}`} />
        <Indicateur icone="alerte" libelle="Impayés à ce jour" valeur={nombre(stats.montantImpayes)} unite="TND"
          detail={`${pluriel(stats.nombreImpayes, 'échéance')}, toutes périodes`} lien="#impayes" />
      </ul>

      <div className={`grille-graph${actualisation ? ' tb-attente' : ''}`}>
        <CarteGraphique titre="Encaissements par mois" sousTitre="Paiements reçus, selon leur date">
          {aucunEncaissement && <p className="vide">Aucun paiement reçu sur la période.</p>}
          <ColonnesGroupees points={encaissements} series={seriesEncaissements} formater={montant} formatAxe={axeMontant}
            description={`Loyers et ventes encaissés par mois, ${periode}`} />
          <DonneesTableau colonnes={['Mois', 'Loyers', 'Ventes']}
            lignes={encaissements.map((p) => [p.etiquetteLongue, montant(p.valeurs.loyers), montant(p.valeurs.ventes)])} />
        </CarteGraphique>

        <CarteGraphique titre="Taux de recouvrement par mois"
          sousTitre="Part réglée des loyers dont l'échéance tombe dans le mois">
          {stats.tauxRecouvrement === null
            ? <p className="vide">Aucune échéance de loyer sur la période.</p>
            : <Courbe points={recouvrement} couleur={COULEURS.loyers} maxFixe={100} formatAxe={(v) => `${v} %`}
                formater={pourcentage} description={`Taux de recouvrement par mois, ${periode}`} />}
          <DonneesTableau colonnes={['Mois', 'Loyers dus', 'Réglés', 'Taux']}
            lignes={stats.recouvrementParMois.map((m, i) => [recouvrement[i].etiquetteLongue, montant(m.loyersDus),
              montant(m.loyersPayes), m.taux === null ? '-' : pourcentage(m.taux)])} />
        </CarteGraphique>

        <CarteGraphique titre="État des échéances de la période"
          sousTitre="Statut actuel des échéances de la période ; « En retard » inclut les retards déjà en partie réglés"
          action={<a className="ss-voir-plus" href="#impayes">Voir les impayés <Icone nom="fleche" /></a>}>
          {nombreEcheances === 0 ? <p className="vide">Aucune échéance de loyer sur la période.</p> : (
            <Anneau parts={partsEcheances} unite="échéances" />
          )}
          <DonneesTableau colonnes={['État', 'Échéances', 'Montant dû', 'Réglé']}
            lignes={partsEcheances.map((p) => [p.libelle, p.valeur, montant(p.montantDu), montant(p.montantPaye)])} />
        </CarteGraphique>

        <CarteGraphique titre="Loyers encaissés par propriétaire"
          sousTitre="Paiements de loyer reçus sur la période (10 premiers)">
          {proprietaires.length === 0
            ? <p className="vide">Aucun loyer encaissé sur la période.</p>
            : <BarresHorizontales lignes={proprietaires} couleur={COULEURS.loyers} formater={tnd} />}
          {proprietaires.length > 0 && (
            <DonneesTableau colonnes={['Propriétaire', 'Montant']}
              lignes={proprietaires.map((p) => [p.libelle, montant(p.valeur)])} />
          )}
        </CarteGraphique>
      </div>
    </>
  )
}

export default Paiements
