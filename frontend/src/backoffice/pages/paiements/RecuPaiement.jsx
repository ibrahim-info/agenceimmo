import { useParams } from 'react-router'
import Recu from '../../../components/Recu'

function RecuPaiement() {
  return <Recu id={useParams().id} />
}

export default RecuPaiement
