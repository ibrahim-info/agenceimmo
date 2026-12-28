import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router'
import AdminLayout from '../backoffice/layouts/AdminLayout'
import ActualiteFormulaire from '../backoffice/pages/actualites/ActualiteFormulaire'
import ActualitesListe from '../backoffice/pages/actualites/ActualitesListe'
import Clients from '../backoffice/pages/Clients'
import ClientDetail from '../backoffice/pages/clients/ClientDetail'
import ClientFormulaire from '../backoffice/pages/clients/ClientFormulaire'
import Dashboard from '../backoffice/pages/Dashboard'
import LoginPro from '../backoffice/pages/Login'
import Utilisateurs from '../backoffice/pages/Utilisateurs'
import BienDetail from '../backoffice/pages/biens/BienDetail'
import BienFormulaire from '../backoffice/pages/biens/BienFormulaire'
import BiensListe from '../backoffice/pages/biens/BiensListe'
import ContratDetail from '../backoffice/pages/contrats/ContratDetail'
import ContratFormulaire from '../backoffice/pages/contrats/ContratFormulaire'
import ContratsListe from '../backoffice/pages/contrats/ContratsListe'
import JournalPaiements from '../backoffice/pages/paiements/JournalPaiements'
import Paiements from '../backoffice/pages/paiements/Paiements'
import RecuPaiement from '../backoffice/pages/paiements/RecuPaiement'
import VisiteDetail from '../backoffice/pages/visites/VisiteDetail'
import VisiteFormulaire from '../backoffice/pages/visites/VisiteFormulaire'
import VisitesListe from '../backoffice/pages/visites/VisitesListe'
import ProprietaireDetail from '../backoffice/pages/proprietaires/ProprietaireDetail'
import ProprietaireFormulaire from '../backoffice/pages/proprietaires/ProprietaireFormulaire'
import ProprietairesClassement from '../backoffice/pages/proprietaires/ProprietairesClassement'
import ProprietairesListe from '../backoffice/pages/proprietaires/ProprietairesListe'
import ClientLayout from '../frontoffice/layouts/ClientLayout'
import BienDetails from '../frontoffice/pages/BienDetails'
import Catalogue from '../frontoffice/pages/Catalogue'
import Contact from '../frontoffice/pages/Contact'
import Home from '../frontoffice/pages/Home'
import Login from '../frontoffice/pages/Login'
import MaVisite from '../frontoffice/pages/MaVisite'
import MesContrats from '../frontoffice/pages/MesContrats'
import MesPaiements from '../frontoffice/pages/MesPaiements'
import MonContrat from '../frontoffice/pages/MonContrat'
import MesVisites from '../frontoffice/pages/MesVisites'
import MonEspace from '../frontoffice/pages/MonEspace'
import MonRecu from '../frontoffice/pages/MonRecu'
import Presentation from '../frontoffice/pages/Presentation'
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
          <Route path="presentation" element={<Presentation />} />
          <Route path="contact" element={<Contact />} />
          <Route path="biens/:id" element={<BienDetails />} />
          <Route path="connexion" element={<Login />} />
          <Route path="inscription" element={<Register />} />
          <Route path="mon-espace" element={<ProtectedRoute connexion="/connexion" />}>
            <Route element={<RoleRoute roles={['CLIENT']} />}>
              {/* Les rubriques s'affichent sous les onglets de MonEspace */}
              <Route element={<MonEspace />}>
                <Route index element={null} />
                <Route path="visites" element={<MesVisites />} />
                <Route path="visites/:id" element={<MaVisite />} />
                <Route path="contrats" element={<MesContrats />} />
                <Route path="contrats/:id" element={<MonContrat />} />
                <Route path="paiements" element={<MesPaiements />} />
                <Route path="paiements/:id/recu" element={<MonRecu />} />
                <Route path="profil" element={<Profil />} />
              </Route>
            </Route>
          </Route>
          <Route path="*" element={<p>Page introuvable. <Link to="/">Retour à l'accueil</Link></p>} />
        </Route>

        {/* Back Office */}
        <Route path="espace-pro/connexion" element={<LoginPro />} />
        <Route path="espace-pro" element={<ProtectedRoute connexion="/espace-pro/connexion" />}>
          <Route element={<RoleRoute roles={['AGENT', 'ADMIN', 'DIRECTEUR']} />}>
            <Route element={<AdminLayout />}>
              <Route index element={<Navigate to="dashboard" replace />} />
              <Route path="dashboard" element={<Dashboard />} />
              <Route path="biens">
                <Route index element={<BiensListe />} />
                <Route path=":id" element={<BienDetail />} />
                <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
                  <Route path="nouveau" element={<BienFormulaire key="nouveau" />} />
                  <Route path=":id/modifier" element={<BienFormulaire key="modifier" />} />
                </Route>
              </Route>
              <Route path="proprietaires">
                <Route index element={<ProprietairesListe />} />
                <Route path="classement" element={<ProprietairesClassement />} />
                <Route path=":id" element={<ProprietaireDetail />} />
                <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
                  <Route path="nouveau" element={<ProprietaireFormulaire key="nouveau" />} />
                  <Route path=":id/modifier" element={<ProprietaireFormulaire key="modifier" />} />
                </Route>
              </Route>
              <Route path="clients">
                <Route index element={<Clients />} />
                <Route path=":id" element={<ClientDetail />} />
                <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
                  <Route path="nouveau" element={<ClientFormulaire key="nouveau" />} />
                  <Route path=":id/modifier" element={<ClientFormulaire key="modifier" />} />
                </Route>
              </Route>
              <Route path="visites">
                <Route index element={<VisitesListe />} />
                <Route path=":id" element={<VisiteDetail />} />
                <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
                  <Route path="nouvelle" element={<VisiteFormulaire />} />
                </Route>
              </Route>
              <Route path="contrats">
                <Route index element={<ContratsListe />} />
                <Route path=":id" element={<ContratDetail />} />
                {/* Un contrat est établi au nom de l'agent connecté : l'administrateur n'en établit pas */}
                <Route element={<RoleRoute roles={['AGENT']} />}>
                  <Route path="nouveau" element={<ContratFormulaire key="nouveau" />} />
                  <Route path=":id/modifier" element={<ContratFormulaire key="modifier" />} />
                </Route>
              </Route>
              <Route path="paiements">
                <Route index element={<Paiements />} />
                <Route path="journal" element={<JournalPaiements />} />
                <Route path="recus/:id" element={<RecuPaiement />} />
              </Route>
              <Route path="actualites">
                <Route index element={<ActualitesListe />} />
                <Route element={<RoleRoute roles={['AGENT', 'ADMIN']} />}>
                  <Route path="nouvelle" element={<ActualiteFormulaire key="nouvelle" />} />
                  <Route path=":id/modifier" element={<ActualiteFormulaire key="modifier" />} />
                </Route>
              </Route>
              <Route path="profil" element={<Profil />} />
              <Route element={<RoleRoute roles={['ADMIN', 'DIRECTEUR']} />}>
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
