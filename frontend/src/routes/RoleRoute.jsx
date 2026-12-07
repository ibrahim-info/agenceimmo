import { Navigate, Outlet } from 'react-router'
import { accueil, useAuth } from '../contexts/AuthContext'

// À placer sous ProtectedRoute : renvoie vers son espace un utilisateur sans le rôle demandé.
function RoleRoute({ roles }) {
  const { utilisateur } = useAuth()
  if (roles.includes(utilisateur.role)) return <Outlet />
  return <Navigate to={accueil(utilisateur.role)} replace state={{ refus: "Vous n'avez pas accès à cette page." }} />
}

export default RoleRoute
