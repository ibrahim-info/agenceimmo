// Récupère ce qui n'est pas dans git : les images du site et les données de base.
// Fonctionne sous Linux, macOS et Windows, sans dépendance. Lancé par demarrer.sh, ou à la main :
//   node scripts/preparer.mjs                     images, puis données
//   node scripts/preparer.mjs images              images manquantes seulement
//   node scripts/preparer.mjs donnees             données, seulement si la base ne contient aucun bien
//   node scripts/preparer.mjs donnees --forcer    recharge les données de démonstration
import { spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, readFileSync, renameSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const RACINE = join(dirname(fileURLToPath(import.meta.url)), '..')
const API = process.env.API_URL ?? 'http://localhost:8081/api'
const CONTENEUR = process.env.DB_CONTENEUR ?? 'agenceimmo-db'

// Chaque SOURCES.md contient un tableau « fichier | page d'origine » : c'est la liste des images à télécharger
const DOSSIERS = [
  { sources: 'frontend/public/images/accueil/SOURCES.md', largeur: 1920 },
  { sources: 'frontend/public/images/villes/SOURCES.md', largeur: 960 },
  // Photos des biens de démonstration, servies par le backend (app.photos.dossier)
  { sources: 'database/demo/photos/SOURCES.md', largeur: 1200, destination: process.env.APP_PHOTOS_DOSSIER ?? 'uploads/photos' },
]
const SCRIPTS_SQL = ['biens-demo.sql', 'activite-demo.sql', 'actualites-demo.sql']

const pause = (ms) => new Promise((r) => setTimeout(r, ms))

// Adresse du fichier image à partir de sa page Pexels ou Wikimedia Commons
function adresseImage(page, largeur) {
  const pexels = page.match(/pexels\.com\/photo\/(\d+)/)
  if (pexels) {
    return `https://images.pexels.com/photos/${pexels[1]}/pexels-photo-${pexels[1]}.jpeg?auto=compress&cs=tinysrgb&w=${largeur}`
  }
  const commons = page.match(/commons\.wikimedia\.org\/wiki\/File:(.+)$/)
  if (commons) return `https://commons.wikimedia.org/wiki/Special:FilePath/${commons[1]}?width=${largeur}`
  throw new Error(`source inconnue : ${page}`)
}

async function telecharger({ fichier, url }) {
  for (let essai = 1; ; essai++) {
    try {
      const reponse = await fetch(url, {
        headers: { 'User-Agent': 'Mozilla/5.0 (compatible; script-de-projet)' },
        signal: AbortSignal.timeout(30_000),
      })
      if (!reponse.ok) throw new Error(`réponse ${reponse.status}`)
      if (!reponse.headers.get('content-type')?.startsWith('image/')) throw new Error("la réponse n'est pas une image")
      // Écrit à côté puis renommé : une coupure ne laisse pas d'image incomplète
      writeFileSync(`${fichier}.part`, Buffer.from(await reponse.arrayBuffer()))
      renameSync(`${fichier}.part`, fichier)
      return
    } catch (erreur) {
      if (essai === 2) throw erreur
      await pause(2000)
    }
  }
}

async function images() {
  const manquantes = []
  for (const { sources, largeur, destination } of DOSSIERS) {
    const dossier = join(RACINE, destination ?? dirname(sources))
    mkdirSync(dossier, { recursive: true })
    for (const [, nom, page] of readFileSync(join(RACINE, sources), 'utf8').matchAll(/^\| (\S+\.jpg) \| (\S+) \|/gm)) {
      const fichier = join(dossier, nom)
      if (!existsSync(fichier)) manquantes.push({ nom, fichier, url: adresseImage(page, largeur) })
    }
  }
  if (manquantes.length === 0) return console.log('Images : toutes présentes.')

  console.log(`Images : téléchargement de ${manquantes.length} fichier(s)...`)
  let echecs = 0
  const file = [...manquantes]
  // Quatre téléchargements à la fois, pour ne pas surcharger les sites
  await Promise.all(Array.from({ length: 4 }, async () => {
    for (let image = file.shift(); image; image = file.shift()) {
      try {
        await telecharger(image)
      } catch (erreur) {
        echecs++
        console.error(`  ${image.nom} : ${erreur.message}`)
      }
    }
  }))
  console.log(`Images : ${manquantes.length - echecs} téléchargée(s), ${echecs} échec(s).`)
  if (echecs) {
    console.error('Relancez « node scripts/preparer.mjs images » pour récupérer les images manquantes.')
    process.exitCode = 1
  }
}

function mysql(sql) {
  const commande = 'mysql -N -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" agence_immobiliere'
  const { status, stdout, stderr, error } = spawnSync('docker', ['exec', '-i', CONTENEUR, 'sh', '-c', commande],
    { input: sql, encoding: 'utf8' })
  if (error || status !== 0) throw new Error(error?.message ?? stderr.trim())
  return stdout.trim()
}

// Le backend doit avoir démarré : il met les tables à jour et crée l'administrateur du fichier .env
async function attendreBackend() {
  console.log('Données : attente du backend...')
  const limite = Date.now() + 5 * 60_000
  while (Date.now() < limite) {
    const pret = await fetch(`${API}/catalogue?size=1`, { signal: AbortSignal.timeout(5000) }).then((r) => r.ok, () => false)
    if (pret) return
    await pause(2000)
  }
  throw new Error(`le backend ne répond pas sur ${API}`)
}

async function donnees(forcer) {
  await attendreBackend()
  if (!forcer && mysql('SELECT COUNT(*) FROM bien') !== '0') {
    return console.log('Données : la base contient déjà des biens, rien n\'est chargé.')
  }
  for (const script of SCRIPTS_SQL) mysql(readFileSync(join(RACINE, 'database/demo', script), 'utf8'))
  console.log(`Données de base chargées. Comptes (mot de passe demo2026) :
  espace pro    : agent@sweetspace.test, directeur@sweetspace.test, admin@sweetspace.test
  espace client : amira@client.test, youssef@client.test, mariem@client.test, karim@client.test, salma@client.test`)
}

const [action, option] = process.argv.slice(2)
if (![undefined, 'images', 'donnees'].includes(action) || ![undefined, '--forcer'].includes(option)) {
  console.error('Usage : node scripts/preparer.mjs [images | donnees [--forcer]]')
  process.exit(2)
}
try {
  if (action !== 'donnees') await images()
  if (action !== 'images') await donnees(option === '--forcer')
} catch (erreur) {
  console.error(`Échec : ${erreur.message}`)
  process.exitCode = 1
}
