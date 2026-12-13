// Graphiques du tableau de bord, dessinés en SVG/HTML pour ne pas ajouter de dépendance.
// Règles communes : traits fins, 2 px d'espace entre segments, infobulle au survol (et au clavier),
// légende pour plusieurs séries, et un tableau des données sous chaque graphique.
import { useLayoutEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { moisAnnee } from '../../utils/format'

const etiquetteMois = ({ annee, mois }, i) => {
  const court = new Date(annee, mois - 1).toLocaleDateString('fr-FR', { month: 'short' })
  return mois === 1 || i === 0 ? `${court} ${String(annee).slice(2)}` : court
}
// Points d'une série mensuelle { annee, mois, … } : étiquette courte (axe) et longue (infobulle, tableau)
export const pointsMensuels = (series, valeur) => series.map((m, i) => ({
  cle: `${m.annee}-${m.mois}`, etiquette: etiquetteMois(m, i), etiquetteLongue: moisAnnee(m.mois, m.annee), ...valeur(m),
}))

export const pourcent = (valeur, total) => (total ? Math.round((valeur / total) * 100) : 0)

// Largeur réelle d'un conteneur, pour dessiner le SVG à l'échelle 1 (textes non déformés)
function useLargeur() {
  const ref = useRef(null)
  const [largeur, setLargeur] = useState(0)
  useLayoutEffect(() => {
    const element = ref.current
    if (!element) return undefined
    const observateur = new ResizeObserver(([entree]) => setLargeur(entree.contentRect.width))
    observateur.observe(element)
    return () => observateur.disconnect()
  }, [])
  return [ref, largeur]
}

// Maximum « rond » de l'axe et graduations (au plus 5)
function echelle(max) {
  if (max <= 4) return { max: 4, pas: 1 }
  const brut = max / 4
  const puissance = 10 ** Math.floor(Math.log10(brut))
  const pas = [1, 2, 5, 10].map((m) => m * puissance).find((p) => p >= brut)
  return { max: Math.ceil(max / pas) * pas, pas }
}

function Infobulle({ x, y, largeur, children }) {
  const gauche = Math.min(Math.max(x, 80), Math.max(largeur - 80, 80))
  return (
    <div className="graph-infobulle" style={{ left: gauche, top: y }} role="status">
      {children}
    </div>
  )
}

// Tableau des valeurs, replié : alternative accessible et lisible sans les couleurs
export function DonneesTableau({ colonnes, lignes }) {
  return (
    <details className="graph-donnees">
      <summary>Voir les données</summary>
      <table>
        <thead><tr>{colonnes.map((c, i) => <th key={c} className={i ? 'nombre' : undefined}>{c}</th>)}</tr></thead>
        <tbody>
          {lignes.map(([premiere, ...valeurs]) => (
            <tr key={premiere}>
              <td>{premiere}</td>
              {valeurs.map((v, i) => <td key={i} className="nombre">{v}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </details>
  )
}

export function Legende({ series, masquees, onBasculer }) {
  return (
    <ul className="graph-legende">
      {series.map(({ cle, libelle, couleur, valeur, lien }) => {
        const pastille = <span className="graph-pastille" style={{ background: couleur }} aria-hidden="true" />
        const texte = <>{pastille}<span>{libelle}</span>{valeur !== undefined && <strong>{valeur}</strong>}</>
        return (
          <li key={cle}>
            {onBasculer && (
              <button type="button" aria-pressed={!masquees.has(cle)} onClick={() => onBasculer(cle)}
                title={masquees.has(cle) ? 'Afficher ce statut' : 'Masquer ce statut'}
                className={masquees.has(cle) ? 'graph-masquee' : undefined}>{texte}</button>
            )}
            {!onBasculer && lien && <Link to={lien}>{texte}</Link>}
            {!onBasculer && !lien && <span className="graph-legende-element">{texte}</span>}
          </li>
        )
      })}
    </ul>
  )
}

/** Anneau : parts d'un tout. Chaque part est cliquable (lien), survolée elle s'affiche au centre. */
export function Anneau({ parts, unite }) {
  const navigate = useNavigate()
  const [actif, setActif] = useState(null)
  const total = parts.reduce((s, p) => s + p.valeur, 0)
  const taille = 190
  const rayon = 78
  const epaisseur = 26
  const circonference = 2 * Math.PI * rayon
  const visibles = parts.filter((p) => p.valeur > 0)
  const espace = visibles.length > 1 ? 2 : 0
  const selection = parts.find((p) => p.cle === actif)

  let debut = 0
  const arcs = visibles.map((part) => {
    const longueur = (part.valeur / total) * circonference
    const arc = { ...part, debut, longueur: Math.max(longueur - espace, 0.5) }
    debut += longueur
    return arc
  })

  return (
    <div className="graph-anneau">
      <svg viewBox={`0 0 ${taille} ${taille}`} width={taille} height={taille} role="img"
        aria-label={parts.map((p) => `${p.libelle} : ${p.valeur}`).join(', ')}>
        <circle cx={taille / 2} cy={taille / 2} r={rayon} fill="none" stroke="var(--graph-grille)" strokeWidth={epaisseur} />
        {arcs.map((arc) => (
          <circle key={arc.cle} cx={taille / 2} cy={taille / 2} r={rayon} fill="none" stroke={arc.couleur}
            strokeWidth={actif === arc.cle ? epaisseur + 6 : epaisseur}
            strokeDasharray={`${arc.longueur} ${circonference}`} strokeDashoffset={-arc.debut}
            transform={`rotate(-90 ${taille / 2} ${taille / 2})`}
            opacity={actif && actif !== arc.cle ? 0.35 : 1} className={arc.lien ? 'graph-arc graph-arc-lien' : 'graph-arc'}
            onPointerEnter={() => setActif(arc.cle)} onPointerLeave={() => setActif(null)}
            onClick={() => arc.lien && navigate(arc.lien)} />
        ))}
        <text x="50%" y="47%" textAnchor="middle" className="graph-centre-valeur">
          {selection ? selection.valeur : total}
        </text>
        <text x="50%" y="60%" textAnchor="middle" className="graph-centre-libelle">
          {selection ? `${pourcent(selection.valeur, total)} %` : unite}
        </text>
      </svg>
      <ul className="graph-legende graph-legende-colonne" onPointerLeave={() => setActif(null)}>
        {parts.map((p) => (
          <li key={p.cle} onPointerEnter={() => setActif(p.cle)}>
            {(() => {
              const contenu = (
                <>
                  <span className="graph-pastille" style={{ background: p.couleur }} aria-hidden="true" />
                  <span>{p.libelle}</span>
                  <strong>{p.valeur}</strong>
                  <small>{pourcent(p.valeur, total)} %</small>
                </>
              )
              return p.lien
                ? <Link to={p.lien} title={p.detail} onFocus={() => setActif(p.cle)} onBlur={() => setActif(null)}>{contenu}</Link>
                : <span className="graph-legende-ligne" title={p.detail}>{contenu}</span>
            })()}
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Barre partagée en deux (ou plus) : répartition simple, étiquetée directement. */
export function BarrePartagee({ parts }) {
  const total = parts.reduce((s, p) => s + p.valeur, 0)
  return (
    <div className="graph-partage">
      <div className="graph-partage-barre">
        {parts.filter((p) => p.valeur > 0).map((p) => (
          <Link key={p.cle} to={p.lien} style={{ flexGrow: p.valeur, background: p.couleur }}
            title={`${p.libelle} : ${p.valeur} (${pourcent(p.valeur, total)} %)`}>
            <span className="visuellement-cache">{p.libelle} : {p.valeur}</span>
          </Link>
        ))}
      </div>
      <ul className="graph-partage-legende">
        {parts.map((p) => (
          <li key={p.cle}>
            <span className="graph-pastille" style={{ background: p.couleur }} aria-hidden="true" />
            <span>{p.libelle}</span>
            <strong>{pourcent(p.valeur, total)} %</strong>
            <small>{p.valeur} bien{p.valeur > 1 ? 's' : ''}</small>
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Barres horizontales d'une seule série, valeur au bout de la barre ; chaque ligne est un lien. */
export function BarresHorizontales({ lignes, couleur, formater = String }) {
  const max = Math.max(1, ...lignes.map((l) => l.valeur))
  const total = lignes.reduce((s, l) => s + l.valeur, 0)
  return (
    <ul className="graph-barres">
      {lignes.map((l) => (
        <li key={l.cle}>
          <Link to={l.lien} title={`${l.libelle} : ${formater(l.valeur)} (${pourcent(l.valeur, total)} % du total)`}>
            <span className="graph-barres-libelle">{l.libelle}</span>
            <span className="graph-barres-piste">
              <span className="graph-barres-barre" style={{ width: `${(l.valeur / max) * 100}%`, background: couleur }} />
            </span>
            <strong>{formater(l.valeur)}</strong>
          </Link>
        </li>
      ))}
    </ul>
  )
}

// Cadre commun aux graphiques mensuels : axe vertical, étiquettes des mois, survol à la souris et au clavier
function useAxeMensuel(points, maxDonnees, { formatAxe = String, maxFixe } = {}) {
  const [ref, largeur] = useLargeur()
  const [index, setIndex] = useState(null)
  const hauteur = 230
  const marges = { haut: 18, droite: 12, bas: 30, gauche: formatAxe === String ? 34 : 52 }
  const { max, pas } = maxFixe ? { max: maxFixe, pas: maxFixe / 4 } : echelle(maxDonnees)
  const utile = { l: Math.max(largeur - marges.gauche - marges.droite, 0), h: hauteur - marges.haut - marges.bas }
  const bande = points.length ? utile.l / points.length : 0
  const x = (i) => marges.gauche + bande * (i + 0.5)
  const y = (v) => marges.haut + utile.h * (1 - v / max)
  const graduations = Array.from({ length: Math.round(max / pas) + 1 }, (_, i) => i * pas)
  const frequence = Math.ceil(points.length / Math.max(Math.floor(utile.l / 46), 1))

  function survoler(evenement) {
    const rect = evenement.currentTarget.getBoundingClientRect()
    const i = Math.floor((evenement.clientX - rect.left - marges.gauche) / bande)
    setIndex(i >= 0 && i < points.length ? i : null)
  }

  function clavier(evenement) {
    if (evenement.key === 'ArrowRight') setIndex((i) => Math.min((i ?? -1) + 1, points.length - 1))
    else if (evenement.key === 'ArrowLeft') setIndex((i) => Math.max((i ?? points.length) - 1, 0))
    else if (evenement.key === 'Escape') setIndex(null)
    else return
    evenement.preventDefault()
  }

  const axe = (
    <>
      {graduations.map((g) => (
        <g key={g}>
          <line x1={marges.gauche} x2={largeur - marges.droite} y1={y(g)} y2={y(g)} className="graph-grille" />
          <text x={marges.gauche - 8} y={y(g)} dy="0.32em" textAnchor="end" className="graph-axe">{formatAxe(g)}</text>
        </g>
      ))}
      {points.map((p, i) => (i % frequence === (points.length - 1) % frequence) && (
        <text key={p.cle} x={x(i)} y={hauteur - 8} textAnchor="middle" className="graph-axe">{p.etiquette}</text>
      ))}
    </>
  )

  const proprietesSvg = {
    width: largeur, height: hauteur, tabIndex: 0, onPointerMove: survoler, onPointerLeave: () => setIndex(null),
    onKeyDown: clavier, onBlur: () => setIndex(null), className: 'graph-svg',
  }
  return { ref, largeur, x, y, bande, index, axe, proprietesSvg }
}

/** Courbe d'une série mensuelle, avec aplat léger, repère vertical et infobulle.
 *  Une valeur null (mois sans donnée) interrompt la ligne. */
export function Courbe({ points, couleur, description, formater, formatAxe, maxFixe }) {
  const valeurs = points.map((p) => p.valeur ?? 0)
  const { ref, largeur, x, y, index, axe, proprietesSvg } =
    useAxeMensuel(points, Math.max(0, ...valeurs), { formatAxe, maxFixe })
  // Tronçons de points consécutifs renseignés
  const troncons = []
  points.forEach((p, i) => {
    if (p.valeur === null) return
    if (i === 0 || points[i - 1].valeur === null) troncons.push([])
    troncons.at(-1).push(i)
  })
  const trace = (t) => t.map((i, n) => `${n ? 'L' : 'M'}${x(i)},${y(points[i].valeur)}`).join(' ')
  const renseignes = points.map((p, i) => i).filter((i) => points[i].valeur !== null)
  const dernier = renseignes.at(-1)
  const marque = index !== null ? (points[index].valeur !== null ? index : null) : dernier

  return (
    <div className="graph-cadre" ref={ref}>
      {largeur > 0 && (
        <svg {...proprietesSvg} role="img" aria-label={description}>
          {axe}
          {troncons.map((t) => (
            <g key={t[0]}>
              {t.length > 1 && <path d={`${trace(t)} L${x(t.at(-1))},${y(0)} L${x(t[0])},${y(0)} Z`} fill={couleur} opacity="0.1" />}
              <path d={trace(t)} fill="none" stroke={couleur} strokeWidth="2" strokeLinejoin="round" strokeLinecap="round" />
              {t.length === 1 && <circle cx={x(t[0])} cy={y(points[t[0]].valeur)} r="3" fill={couleur} />}
            </g>
          ))}
          {index !== null && <line x1={x(index)} x2={x(index)} y1={y(0)} y2={18} className="graph-repere" />}
          {marque !== null && marque !== undefined && (
            <circle cx={x(marque)} cy={y(points[marque].valeur)} r="5" fill={couleur} stroke="#fff" strokeWidth="2" />
          )}
          {index === null && dernier !== undefined && (
            <text x={x(dernier)} y={y(points[dernier].valeur) - 12} textAnchor="end" className="graph-etiquette">
              {formater(points[dernier].valeur)}
            </text>
          )}
        </svg>
      )}
      {index !== null && (
        <Infobulle x={x(index)} y={y(points[index].valeur ?? 0) - 14} largeur={largeur}>
          <span>{points[index].etiquetteLongue}</span>
          <strong>{points[index].valeur === null ? 'Aucune donnée' : formater(points[index].valeur)}</strong>
          {points[index].detail && <span>{points[index].detail}</span>}
        </Infobulle>
      )}
    </div>
  )
}

// Rectangle aux coins supérieurs arrondis (bout des colonnes), carré sur la ligne de base
function colonne(x, y, l, h, rayon) {
  const r = Math.min(rayon, h, l / 2)
  return `M${x},${y + h} V${y + r} Q${x},${y} ${x + r},${y} H${x + l - r} Q${x + l},${y} ${x + l},${y + r} V${y + h} Z`
}

/** Colonnes empilées par mois ; la légende masque ou affiche une série. */
export function ColonnesEmpilees({ points, series, description }) {
  const [masquees, setMasquees] = useState(new Set())
  const actives = series.filter((s) => !masquees.has(s.cle))
  const totaux = points.map((p) => actives.reduce((s, serie) => s + (p.valeurs[serie.cle] ?? 0), 0))
  const { ref, largeur, x, y, bande, index, axe, proprietesSvg } = useAxeMensuel(points, Math.max(0, ...totaux))
  const epaisseur = Math.max(Math.min(24, bande * 0.6), 4)

  function basculer(cle) {
    setMasquees((avant) => {
      const apres = new Set(avant)
      if (apres.has(cle)) apres.delete(cle)
      else if (apres.size < series.length - 1) apres.add(cle) // au moins une série reste visible
      return apres
    })
  }

  return (
    <>
      <Legende series={series} masquees={masquees} onBasculer={basculer} />
      <div className="graph-cadre" ref={ref}>
        {largeur > 0 && (
          <svg {...proprietesSvg} role="img" aria-label={description}>
            {axe}
            {index !== null && (
              <rect x={x(index) - bande / 2} y={14} width={bande} height={y(0) - 14} className="graph-survol" />
            )}
            {points.map((p, i) => {
              let base = y(0)
              const segments = actives.filter((s) => p.valeurs[s.cle] > 0)
              return segments.map((s, rang) => {
                const hauteur = y(0) - y(p.valeurs[s.cle])
                const haut = base - hauteur
                const dessin = rang === segments.length - 1
                  ? colonne(x(i) - epaisseur / 2, haut, epaisseur, Math.max(hauteur - (rang ? 2 : 0), 1), 4)
                  : `M${x(i) - epaisseur / 2},${haut} h${epaisseur} v${Math.max(hauteur - (rang ? 2 : 0), 1)} h${-epaisseur} Z`
                base = haut
                return <path key={s.cle} d={dessin} fill={s.couleur} />
              })
            })}
            {points.length <= 12 && totaux.map((t, i) => t > 0 && (
              <text key={points[i].cle} x={x(i)} y={y(t) - 6} textAnchor="middle" className="graph-etiquette">{t}</text>
            ))}
          </svg>
        )}
        {index !== null && (
          <Infobulle x={x(index)} y={y(totaux[index]) - 10} largeur={largeur}>
            <span>{points[index].etiquetteLongue}</span>
            {actives.map((s) => (
              <span key={s.cle} className="graph-infobulle-ligne">
                <span className="graph-pastille" style={{ background: s.couleur }} aria-hidden="true" />
                {s.libelle}<strong>{points[index].valeurs[s.cle] ?? 0}</strong>
              </span>
            ))}
            <span className="graph-infobulle-ligne">Total<strong>{totaux[index]}</strong></span>
          </Infobulle>
        )}
      </div>
    </>
  )
}

/** Colonnes groupées par mois (une colonne par série, côte à côte) pour comparer des montants. */
export function ColonnesGroupees({ points, series, description, formater, formatAxe }) {
  const max = Math.max(0, ...points.flatMap((p) => series.map((s) => p.valeurs[s.cle] ?? 0)))
  const { ref, largeur, x, y, bande, index, axe, proprietesSvg } = useAxeMensuel(points, max, { formatAxe })
  const epaisseur = Math.max(Math.min(18, (bande * 0.7 - 2 * (series.length - 1)) / series.length), 3)
  const groupe = epaisseur * series.length + 2 * (series.length - 1)

  return (
    <>
      <Legende series={series} masquees={new Set()} />
      <div className="graph-cadre" ref={ref}>
        {largeur > 0 && (
          <svg {...proprietesSvg} role="img" aria-label={description}>
            {axe}
            {index !== null && (
              <rect x={x(index) - bande / 2} y={14} width={bande} height={y(0) - 14} className="graph-survol" />
            )}
            {points.map((p, i) => series.map((s, rang) => {
              const valeur = p.valeurs[s.cle] ?? 0
              if (valeur <= 0) return null
              const gauche = x(i) - groupe / 2 + rang * (epaisseur + 2)
              return <path key={s.cle} d={colonne(gauche, y(valeur), epaisseur, Math.max(y(0) - y(valeur), 1), 4)}
                fill={s.couleur} className="graph-colonne" />
            }))}
          </svg>
        )}
        {index !== null && (
          <Infobulle x={x(index)} y={y(Math.max(...series.map((s) => points[index].valeurs[s.cle] ?? 0))) - 10} largeur={largeur}>
            <span>{points[index].etiquetteLongue}</span>
            {series.map((s) => (
              <span key={s.cle} className="graph-infobulle-ligne">
                <span className="graph-pastille" style={{ background: s.couleur }} aria-hidden="true" />
                {s.libelle}<strong>{formater(points[index].valeurs[s.cle] ?? 0)}</strong>
              </span>
            ))}
          </Infobulle>
        )}
      </div>
    </>
  )
}
