import { useParams } from 'react-router'
import Recu from '../../components/Recu'

// Reçu d'un paiement du client connecté
function MonRecu() {
  return <Recu id={useParams().id} client />
}

export default MonRecu
