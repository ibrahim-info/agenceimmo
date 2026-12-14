import { useState } from 'react'
import Alerte from '../../components/Alerte'
import BadgeActif from '../../components/BadgeActif'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { utilisateurService } from '../../services/utilisateurService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

function Clients() {
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(
    () => utilisateurService.rechercher({ ...filtres, role: 'CLIENT', size: 20 }),
    [cle],
  )
  const [edition, setEdition] = useState(null)
  const [message, setMessage] = useState(null)

  async function changerActivation(client) {
    try {
      await (client.actif
        ? utilisateurService.desactiver(client.id)
        : utilisateurService.activer(client.id))
      setMessage({ type: 'succes', texte: client.actif ? 'Compte client désactivé.' : 'Compte client activé.' })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  function enregistrer() {
    setEdition(null)
    setMessage({ type: 'succes', texte: 'Les informations du client ont été mises à jour.' })
    recharger()
  }

  return (
    <>
      <h1>Clients</h1>
      <Alerte type={message?.type}>{message?.texte}</Alerte>
      <Alerte>{erreur?.message}</Alerte>
      {!donnees && !erreur && <p>Chargement des clients…</p>}
      {donnees?.content.length === 0 && <p className="vide">Aucun client enregistré.</p>}
      {donnees?.content.length > 0 && (
        <>
          <div className="tableau-defilant">
            <table>
              <thead>
                <tr><th>Client</th><th>Email</th><th>Téléphone</th><th>Inscription</th><th>État</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {donnees.content.map((client) => (
                  <tr key={client.id}>
                    <td data-label="Client">{client.prenom} {client.nom}</td>
                    <td data-label="Email">{client.email}</td>
                    <td data-label="Téléphone">{client.telephone || '—'}</td>
                    <td data-label="Inscription">{client.dateCreation?.replace('T', ' ') ?? '—'}</td>
                    <td data-label="État"><BadgeActif actif={client.actif} /></td>
                    <td>
                      <div className="actions">
                        <button type="button" onClick={() => setEdition(client)}>Modifier</button>
                        <button type="button" onClick={() => changerActivation(client)}>
                          {client.actif ? 'Désactiver' : 'Activer'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />
        </>
      )}
      {edition && (
        <FormulaireClient
          key={edition.id}
          client={edition}
          onEnregistre={enregistrer}
          onAnnuler={() => setEdition(null)}
        />
      )}
    </>
  )
}

function FormulaireClient({ client, onEnregistre, onAnnuler }) {
  const [erreur, setErreur] = useState(null)
  const champ = (name) => ({
    name,
    defaultValue: client[name] ?? '',
    erreur: erreur?.champs[name],
  })

  async function soumettre(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    try {
      await utilisateurService.modifier(client.id, {
        ...valeurs,
        role: 'CLIENT',
        matricule: null,
      })
      onEnregistre()
    } catch (err) {
      setErreur(err)
    }
  }

  return (
    <form onSubmit={soumettre}>
      <fieldset>
        <legend>Modifier {client.prenom} {client.nom}</legend>
        <Champ label="Prénom" name="prenom" required maxLength="255" {...champ('prenom')} />
        <Champ label="Nom" name="nom" required maxLength="255" {...champ('nom')} />
        <Champ label="Email" type="email" required maxLength="255" {...champ('email')} />
        <Champ label="Téléphone" type="tel" maxLength="20" {...champ('telephone')} />
        <Champ
          label="Nouveau mot de passe (facultatif)"
          type="password"
          name="motDePasse"
          minLength="8"
          maxLength="72"
          autoComplete="new-password"
          erreur={erreur?.champs.motDePasse}
        />
        <div className="champ-large">
          <Alerte>{erreur?.message}</Alerte>
          <div className="actions">
            <button type="button" onClick={onAnnuler}>Annuler</button>
            <button className="principal">Enregistrer</button>
          </div>
        </div>
      </fieldset>
    </form>
  )
}

export default Clients
