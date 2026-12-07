import { Link } from 'react-router'
import ConnexionFormulaire from '../../components/ConnexionFormulaire'

function Login() {
  return (
    <ConnexionFormulaire espace="client" titre="Connexion">
      <p>Pas encore de compte ? <Link to="/inscription">Créer un compte</Link></p>
    </ConnexionFormulaire>
  )
}

export default Login
