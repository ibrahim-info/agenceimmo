import { Link } from 'react-router'
import Icone from '../../components/Icone'
import { AGENCE } from '../../utils/agence'

const VALEURS = [
  { icone: 'personne', titre: 'À votre écoute', texte: 'Nous prenons le temps de comprendre votre projet, votre budget et vos priorités avant de vous proposer un bien.' },
  { icone: 'coche', titre: 'Transparence', texte: 'Des annonces vérifiées, des prix clairs et un suivi de chaque étape, de la visite au contrat.' },
  { icone: 'cle', titre: 'Accompagnement', texte: 'Un conseiller dédié vous guide jusqu’à la remise des clés, puis pour le suivi de vos loyers.' },
]

const SERVICES = [
  { titre: 'Vente', texte: 'Appartements, villas, terrains : estimation, mise en valeur de votre bien et accompagnement jusqu’à la signature.', lien: '/biens?offre=VENTE' },
  { titre: 'Location', texte: 'Recherche de locataires sérieux, rédaction du bail et suivi des échéances de loyer.', lien: '/biens?offre=LOCATION' },
  { titre: 'Bureaux et commerces', texte: 'Locaux commerciaux, bureaux et plateaux pour les professionnels.', lien: '/biens?professionnel=true' },
]

function Presentation() {
  return (
    <>
      <section className="ss-bandeau">
        <img src="/images/accueil/hero-3.jpg" alt="" />
        <div className="ss-banniere-voile" />
        <div className="ss-conteneur">
          <h1>Présentation</h1>
          <p>{AGENCE.slogan}</p>
        </div>
      </section>

      <section className="ss-section">
        <div className="ss-conteneur ss-deux-colonnes">
          <div>
            <h2 className="ss-titre-principal">Qui sommes-nous ?</h2>
            <div className="ss-trait" />
            <p className="ss-chapeau">{AGENCE.presentation}</p>
            <p>
              Acheteurs, vendeurs, locataires ou propriétaires : notre équipe vous accompagne dans toute la Tunisie, de
              Tunis à Djerba, avec la même exigence de qualité.
            </p>
          </div>
          <img className="ss-illustration" src="/images/accueil/hero-4.jpg" alt="Salon d’un appartement" loading="lazy" />
        </div>
      </section>

      <section className="ss-section ss-fond-gris">
        <div className="ss-conteneur">
          <h2 className="ss-titre-section">Nos valeurs</h2>
          <div className="ss-trait ss-trait-court" />
          <ul className="ss-tuiles">
            {VALEURS.map((v) => (
              <li key={v.titre}>
                <span className="ss-pastille"><Icone nom={v.icone} taille={20} /></span>
                <h3>{v.titre}</h3>
                <p>{v.texte}</p>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="ss-section">
        <div className="ss-conteneur">
          <h2 className="ss-titre-section">Nos services</h2>
          <div className="ss-trait ss-trait-court" />
          <ul className="ss-tuiles">
            {SERVICES.map((s) => (
              <li key={s.titre}>
                <h3>{s.titre}</h3>
                <p>{s.texte}</p>
                <Link to={s.lien} className="ss-voir-plus">Voir les biens <Icone nom="fleche" /></Link>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="ss-section ss-fond-gris" id="mentions-legales">
        <div className="ss-conteneur ss-texte-legal">
          <h2 className="ss-titre-section">Mentions légales</h2>
          <div className="ss-trait ss-trait-court" />
          <h3>Éditeur</h3>
          <p>{AGENCE.nom}, {AGENCE.adresse}. Contact : {AGENCE.email}.</p>
          <h3>Données personnelles</h3>
          <p>
            Les informations saisies lors de la création d’un compte ou d’une demande de visite servent uniquement au
            traitement de vos démarches par l’agence. Vous pouvez les consulter et les modifier depuis votre espace
            client.
          </p>
          <h3>Photographies</h3>
          <p>Les photographies d’illustration proviennent de Pexels et sont utilisées selon la licence Pexels.</p>
        </div>
      </section>
    </>
  )
}

export default Presentation
