import { useState } from 'react'
import Alerte from '../../components/Alerte'
import BadgeActif from '../../components/BadgeActif'
import BoutonConfirmation from '../../components/BoutonConfirmation'
import Champ from '../../components/Champ'
import Pagination from '../../components/Pagination'
import { lectureSeule, useAuth } from '../../contexts/AuthContext'
import { utilisateurService } from '../../services/utilisateurService'
import { lireFormulaire } from '../../utils/formulaire'
import { useChargement } from '../../utils/useChargement'
import { useFiltres } from '../../utils/useFiltres'

const ROLES = { CLIENT: 'Client', AGENT: 'Agent', ADMIN: 'Administrateur', DIRECTEUR: 'Directeur' }
const ROLES_PRO = { AGENT: 'Agent', ADMIN: 'Administrateur', DIRECTEUR: 'Directeur' }
// Valeur fixée par le serveur (UtilisateurService) ; le titulaire du compte la change ensuite depuis son profil
const MOT_DE_PASSE_REINITIALISE = '12345678'

function Utilisateurs() {
  const { utilisateur: moi } = useAuth()
  const { filtres, cle, modifier } = useFiltres()
  const { donnees, erreur, recharger } = useChargement(() => utilisateurService.rechercher(filtres), [cle])
  const [edition, setEdition] = useState(null) // compte modifié, {} pour un nouveau
  const [message, setMessage] = useState({})

  function enregistre() {
    setEdition(null)
    setMessage({ type: 'succes', texte: 'Le compte a été enregistré.' })
    recharger()
  }

  async function changerActivation(compte) {
    try {
      await (compte.actif ? utilisateurService.desactiver(compte.id) : utilisateurService.activer(compte.id))
      setMessage({ type: 'succes', texte: compte.actif ? 'Compte désactivé.' : 'Compte activé.' })
      recharger()
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  async function reinitialiserMotDePasse(compte) {
    try {
      await utilisateurService.reinitialiserMotDePasse(compte.id)
      setMessage({ type: 'succes', texte: `Le mot de passe de ${compte.prenom} ${compte.nom} est réinitialisé à « ${MOT_DE_PASSE_REINITIALISE} ».` })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
    }
  }

  return (
    <>
      <div className="entete">
        <h1>Utilisateurs</h1>
        {!lectureSeule(moi) && (
          <button type="button" className="principal" onClick={() => setEdition({})}>Créer un compte professionnel</button>
        )}
      </div>
      <Alerte type={message.type}>{message.texte}</Alerte>
      {edition && (
        <Formulaire key={edition.id ?? 'nouveau'} compte={edition} onEnregistre={enregistre} onAnnuler={() => setEdition(null)} />
      )}

      <div className="filtres">
        <Champ label="Rôle" vide="Tous" options={ROLES} value={filtres.role ?? ''}
          onChange={(e) => modifier('role', e.target.value)} />
      </div>
      <Alerte>{erreur?.message}</Alerte>
      {donnees && (
        <>
          <table>
            <thead><tr><th>Nom</th><th>Email</th><th>Rôle</th><th>État</th><th>Actions</th></tr></thead>
            <tbody>
              {donnees.content.map((compte) => (
                <tr key={compte.id}>
                  <td>
                    {compte.prenom} {compte.nom}
                    {compte.matricule && <small>Matricule {compte.matricule}</small>}
                    {compte.dateEmbauche && <small>Embauché(e) le {new Date(compte.dateEmbauche).toLocaleDateString('fr-FR')}</small>}
                  </td>
                  <td data-label="Email">{compte.email}</td>
                  <td data-label="Rôle">{ROLES[compte.role]}</td>
                  <td data-label="État"><BadgeActif actif={compte.actif} /></td>
                  <td>
                    {!lectureSeule(moi) && <div className="actions">
                      <button type="button" onClick={() => setEdition(compte)}>Modifier</button>
                      {compte.id !== moi.id && (
                        <>
                          <button type="button" onClick={() => changerActivation(compte)}>
                            {compte.actif ? 'Désactiver' : 'Activer'}
                          </button>
                          <BoutonConfirmation onConfirm={() => reinitialiserMotDePasse(compte)}
                            question={`Réinitialiser le mot de passe de ${compte.prenom} ${compte.nom} à « ${MOT_DE_PASSE_REINITIALISE} » ? Ses sessions ouvertes seront fermées.`}>
                            Réinitialiser le mot de passe
                          </BoutonConfirmation>
                        </>
                      )}
                    </div>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <Pagination resultat={donnees} onChange={(page) => modifier('page', page)} />
        </>
      )}
    </>
  )
}

function Formulaire({ compte, onEnregistre, onAnnuler }) {
  const nouveau = !compte.id
  const [role, setRole] = useState(compte.role ?? 'AGENT')
  const [erreur, setErreur] = useState(null)
  const champ = (name) => ({ name, defaultValue: compte[name] ?? '', erreur: erreur?.champs[name] })

  async function enregistrer(e) {
    e.preventDefault()
    const valeurs = lireFormulaire(e.target)
    try {
      await (nouveau ? utilisateurService.creer(valeurs) : utilisateurService.modifier(compte.id, valeurs))
      onEnregistre()
    } catch (err) {
      setErreur(err)
    }
  }

  return (
    <form onSubmit={enregistrer}>
      <fieldset>
        <legend>{nouveau ? 'Nouveau compte professionnel' : `Modifier ${compte.prenom} ${compte.nom}`}</legend>
        <Champ label="Prénom" required maxLength="255" {...champ('prenom')} />
        <Champ label="Nom" required maxLength="255" {...champ('nom')} />
        <Champ label="Email" type="email" required maxLength="255" {...champ('email')} />
        <Champ label="Téléphone" type="tel" maxLength="20" {...champ('telephone')} />
        <Champ label="Rôle" name="role" required value={role} onChange={(e) => setRole(e.target.value)}
          options={compte.role === 'CLIENT' ? { CLIENT: ROLES.CLIENT } : ROLES_PRO} erreur={erreur?.champs.role} />
        {role === 'AGENT' && (
          <>
            <Champ label="Matricule" maxLength="255" {...champ('matricule')} />
            <Champ label="Date d'embauche" type="date" required max={new Date().toISOString().slice(0, 10)} {...champ('dateEmbauche')} />
          </>
        )}
        {/* Le mot de passe n'est saisi qu'à la création : ensuite, il est réinitialisé depuis la liste */}
        {nouveau && (
          <Champ label="Mot de passe" type="password" name="motDePasse" required minLength="8" maxLength="72"
            autoComplete="new-password" erreur={erreur?.champs.motDePasse} />
        )}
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

export default Utilisateurs
