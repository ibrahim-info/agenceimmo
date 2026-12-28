import { useState } from 'react'
import { Link, useLocation } from 'react-router'
import Alerte from '../../../components/Alerte'
import BoutonConfirmation from '../../../components/BoutonConfirmation'
import Pagination from '../../../components/Pagination'
import { lectureSeule, useAuth } from '../../../contexts/AuthContext'
import { actualiteService } from '../../../services/actualiteService'
import { periode, TYPES_ACTUALITE } from '../../../utils/format'
import { useChargement } from '../../../utils/useChargement'
import { useFiltres } from '../../../utils/useFiltres'

// Un événement passé disparaît du site sans intervention du personnel
function etat(actualite) {
  if (!actualite.publiee) return ['Brouillon', 'badge']
  return actualite.passee ? ['Passé', 'badge badge-termine'] : ['Publié', 'badge badge-disponible']
}

// Actualités et événements affichés sur la page d'accueil du site public
function ActualitesListe() {
  const { utilisateur } = useAuth()
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(() => actualiteService.lister(filtres), [cle])
  const [message, setMessage] = useState({ type: 'succes', texte: useLocation().state?.message })
  const ecriture = !lectureSeule(utilisateur)

  async function supprimer(actualite) {
    try {
      await actualiteService.supprimer(actualite.id)
      setMessage({ type: 'succes', texte: `« ${actualite.titre} » a été supprimé.` })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  return (
    <>
      <div className="entete">
        <h1>Actualités et événements</h1>
        {ecriture && (
          <div className="actions">
            <Link className="bouton principal" to="/espace-pro/actualites/nouvelle">Ajouter</Link>
          </div>
        )}
      </div>
      <p className="discret">La page d'accueil du site affiche les cinq premières publications en ligne, les événements les plus proches d'abord.</p>
      <Alerte type={message.type}>{message.texte}</Alerte>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucune actualité pour le moment : la section n'apparaît pas sur le site.</p>}
      {donnees?.content.length > 0 && (
        <table>
          <thead><tr><th>Titre</th><th>Type</th><th>Date</th><th>Lieu</th><th>État</th>{ecriture && <th>Actions</th>}</tr></thead>
          <tbody>
            {donnees.content.map((actualite) => {
              const [libelle, classe] = etat(actualite)
              return (
                <tr key={actualite.id}>
                  <td>{actualite.titre}</td>
                  <td data-label="Type" style={{ whiteSpace: 'nowrap' }}>{TYPES_ACTUALITE[actualite.type]}</td>
                  <td data-label="Date">{actualite.dateDebut ? periode(actualite.dateDebut, actualite.dateFin) : '-'}</td>
                  <td data-label="Lieu">{actualite.lieu ?? '-'}</td>
                  <td data-label="État"><span className={classe}>{libelle}</span></td>
                  {ecriture && (
                    <td>
                      <div className="actions">
                        <Link className="bouton" to={`/espace-pro/actualites/${actualite.id}/modifier`}>Modifier</Link>
                        <BoutonConfirmation className="danger" onConfirm={() => supprimer(actualite)}
                          question={`Supprimer « ${actualite.titre} » ?`}>
                          Supprimer
                        </BoutonConfirmation>
                      </div>
                    </td>
                  )}
                </tr>
              )
            })}
          </tbody>
        </table>
      )}
      {donnees && <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />}
    </>
  )
}

export default ActualitesListe
