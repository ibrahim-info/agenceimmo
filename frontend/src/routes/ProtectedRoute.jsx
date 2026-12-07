import { Navigate, Outlet } from 'react-router'
import { useAuth } from '../contexts/AuthContext'

// Réserve les pages aux utilisateurs connectés. Le contrôle réel est fait par le backend.
function ProtectedRoute({ connexion }) {
  const { utilisateur } = useAuth()
  if (utilisateur === undefined) return <p className="attente">Chargement…</p>
  return utilisateur ? <Outlet /> : <Navigate to={connexion} replace />
}

export default ProtectedRoute
