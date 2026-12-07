import { Link } from 'react-router'
import ConnexionFormulaire from '../../components/ConnexionFormulaire'

function Login() {
  return (
    <main>
      <ConnexionFormulaire espace="pro" titre="Espace professionnel">
        <p><Link to="/">Retour au site</Link></p>
      </ConnexionFormulaire>
    </main>
  )
}

export default Login
