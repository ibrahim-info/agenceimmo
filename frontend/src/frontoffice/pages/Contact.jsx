import { Link } from 'react-router'
import Icone from '../../components/Icone'
import { accueil, useAuth } from '../../contexts/AuthContext'
import { AGENCE, lienEmail, lienTelephone } from '../../utils/agence'

const CARTE = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(AGENCE.adresse)}`

function Contact() {
  const { utilisateur } = useAuth()
  return (
    <>
      <section className="ss-bandeau">
        <img src="/images/accueil/hero-2.jpg" alt="" />
        <div className="ss-banniere-voile" />
        <div className="ss-conteneur">
          <h1>Contact</h1>
          <p>Une question, un projet ? Notre équipe vous répond.</p>
        </div>
      </section>

      <section className="ss-section">
        <div className="ss-conteneur ss-deux-colonnes">
          <div>
            <h2 className="ss-titre-section">Nos coordonnées</h2>
            <div className="ss-trait ss-trait-court" />
            <ul className="ss-coordonnees">
              <li>
                <span className="ss-pastille"><Icone nom="lieu" taille={20} /></span>
                <div><strong>Adresse</strong><a href={CARTE} target="_blank" rel="noopener noreferrer">{AGENCE.adresse}</a></div>
              </li>
              <li>
                <span className="ss-pastille"><Icone nom="telephone" taille={20} /></span>
                <div>
                  <strong>Téléphone</strong>
                  {AGENCE.telephones.map((numero) => <a key={numero} href={lienTelephone(numero)}>{numero}</a>)}
                </div>
              </li>
              <li>
                <span className="ss-pastille"><Icone nom="email" taille={20} /></span>
                <div><strong>Email</strong><a href={lienEmail()}>{AGENCE.email}</a></div>
              </li>
              <li>
                <span className="ss-pastille"><Icone nom="horloge" taille={20} /></span>
                <div><strong>Horaires</strong><span>{AGENCE.horaires}</span></div>
              </li>
            </ul>
          </div>

          <div>
            <h2 className="ss-titre-section">Comment pouvons-nous vous aider ?</h2>
            <div className="ss-trait ss-trait-court" />
            <ul className="ss-tuiles ss-tuiles-liste">
              <li>
                <h3>Visiter un bien</h3>
                <p>Choisissez un bien dans notre catalogue, puis demandez une visite depuis sa fiche : l’agence vous confirme le créneau dans votre espace client.</p>
                <Link to="/biens" className="ss-voir-plus">Voir les biens <Icone nom="fleche" /></Link>
              </li>
              <li>
                <h3>Vendre ou louer votre propriété</h3>
                <p>Décrivez-nous votre bien : un conseiller vous recontacte pour une estimation.</p>
                <a href={lienEmail(`Confier un bien à ${AGENCE.nom}`)} className="ss-voir-plus">Nous écrire <Icone nom="fleche" /></a>
              </li>
              <li>
                <h3>Suivre vos démarches</h3>
                <p>Visites, contrats, loyers et reçus sont consultables dans votre espace client.</p>
                {utilisateur
                  ? <Link to={accueil(utilisateur.role)} className="ss-voir-plus">Accéder à mon espace <Icone nom="fleche" /></Link>
                  : <Link to="/connexion" className="ss-voir-plus">Se connecter <Icone nom="fleche" /></Link>}
              </li>
            </ul>
          </div>
        </div>
      </section>
    </>
  )
}

export default Contact
