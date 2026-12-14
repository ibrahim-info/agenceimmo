import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router'
import AdminLayout from '../backoffice/layouts/AdminLayout'
import Clients from '../backoffice/pages/Clients'
import Contrats from '../backoffice/pages/Contrats'
import Dashboard from '../backoffice/pages/Dashboard'
import LoginPro from '../backoffice/pages/Login'
import Paiements from '../backoffice/pages/Paiements'
import Utilisateurs from '../backoffice/pages/Utilisateurs'
import Visites from '../backoffice/pages/Visites'
import BienDetail from '../backoffice/pages/biens/BienDetail'
import BienFormulaire from '../backoffice/pages/biens/BienFormulaire'
import BiensListe from '../backoffice/pages/biens/BiensListe'
import ProprietaireDetail from '../backoffice/pages/proprietaires/ProprietaireDetail'
import ProprietaireFormulaire from '../backoffice/pages/proprietaires/ProprietaireFormulaire'
import ProprietairesClassement from '../backoffice/pages/proprietaires/ProprietairesClassement'
import ProprietairesListe from '../backoffice/pages/proprietaires/ProprietairesListe'
import PageAVenir from '../components/PageAVenir'
import ClientLayout from '../frontoffice/layouts/ClientLayout'
import BienDetails from '../frontoffice/pages/BienDetails'
import Catalogue from '../frontoffice/pages/Catalogue'
import Home from '../frontoffice/pages/Home'
import Login from '../frontoffice/pages/Login'
import MonEspace from '../frontoffice/pages/MonEspace'
import Profil from '../frontoffice/pages/Profil'
import Register from '../frontoffice/pages/Register'
import ProtectedRoute from './ProtectedRoute'
import RoleRoute from './RoleRoute'

function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Front Office */}
        <Route element={<ClientLayout />}>
          <Route index element={<Home />} />
          <Route path="biens" element={<Catalogue />} />
          <Route path="biens/:id" element={<BienDetails />} />
          <Route path="connexion" element={<Login />} />
          <Route path="inscription" element={<Register />} />
          <Route path="mon-espace" element={<ProtectedRoute connexion="/connexion" />}>
            <Route element={<RoleRoute roles={['CLIENT']} />}>
              <Route index element={<MonEspace />} />
              <Route path="visites" element={<PageAVenir titre="Mes demandes de visite" />} />
              <Route path="contrats" element={<PageAVenir titre="Mes contrats" />} />
              <Route path="profil" element={<Profil />} />
            </Route>
          </Route>
          <Route path="*" element={<p>Page introuvable. <Link to="/">Retour à l'accueil</Link></p>} />
        </Route>

        {/* Back Office */}
        <Route path="espace-pro/connexion" element={<LoginPro />} />
        <Route path="espace-pro" element={<ProtectedRoute connexion="/espace-pro/connexion" />}>
          <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
            <Route element={<AdminLayout />}>
              <Route index element={<Navigate to="dashboard" replace />} />
              <Route path="dashboard" element={<Dashboard />} />
              <Route path="biens">
                <Route index element={<BiensListe />} />
                <Route path="nouveau" element={<BienFormulaire key="nouveau" />} />
                <Route path=":id" element={<BienDetail />} />
                <Route path=":id/modifier" element={<BienFormulaire key="modifier" />} />
              </Route>
              <Route path="proprietaires">
                <Route index element={<ProprietairesListe />} />
                <Route path="nouveau" element={<ProprietaireFormulaire key="nouveau" />} />
                <Route path="classement" element={<ProprietairesClassement />} />
                <Route path=":id" element={<ProprietaireDetail />} />
                <Route path=":id/modifier" element={<ProprietaireFormulaire key="modifier" />} />
              </Route>
              <Route path="visites" element={<Visites />} />
              <Route path="contrats" element={<Contrats />} />
              <Route path="paiements" element={<Paiements />} />
              <Route element={<RoleRoute roles={['ADMIN']} />}>
                <Route path="clients" element={<Clients />} />
                <Route path="utilisateurs" element={<Utilisateurs />} />
              </Route>
              <Route path="*" element={<p>Page introuvable.</p>} />
            </Route>
          </Route>
        </Route>
      </Routes>
    </BrowserRouter>
  )
}

export default AppRouter
