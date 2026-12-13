package tn.com.agenceimmo.auth;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.com.agenceimmo.ApiTest;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Vérifie les accès avec de vraies connexions (cookie de session).
class AuthApiTest extends ApiTest {

    private static final String COOKIE = "AGENCEIMMO_SESSION";
    private static final String MOT_DE_PASSE = "motdepasse1";

    private long agentId;

    @BeforeEach
    void creerComptes() throws Exception {
        agentId = creer("/api/utilisateurs", compte("agent@auth-test.example", "AGENT"));
        creer("/api/utilisateurs", compte("admin@auth-test.example", "ADMIN"));
        creer("/api/utilisateurs", compte("directeur@auth-test.example", "DIRECTEUR"));
        creer("/api/auth/client/inscription", compte("client@auth-test.example", null));
    }

    // Sans rôle : inscription d'un client, avec son CIN
    private String compte(String email, String role) {
        return """
                {"nom":"Test","prenom":"Compte","email":"%s","motDePasse":"%s"%s}"""
                .formatted(email, MOT_DE_PASSE, role == null ? ",\"cin\":\"" + cin(email) + "\""
                        : ",\"role\":\"" + role + "\",\"dateEmbauche\":\"2024-01-15\"");
    }

    private ResultActions envoyer(Cookie session, HttpMethod methode, String url, String json) throws Exception {
        MockHttpServletRequestBuilder requete = request(methode, url).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(session == null ? requete : requete.cookie(session));
    }

    private ResultActions login(String espace, String email, String motDePasse) throws Exception {
        return envoyer(null, POST, "/api/auth/" + espace + "/login",
                "{\"email\":\"" + email + "\",\"motDePasse\":\"" + motDePasse + "\"}");
    }

    private Cookie connecter(String espace, String email) throws Exception {
        return login(espace, email, MOT_DE_PASSE).andExpect(status().isOk())
                .andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(jsonPath("$.motDePasse").doesNotExist())
                .andReturn().getResponse().getCookie(COOKIE);
    }

    private void verifier(Cookie session, HttpMethod methode, String url, int code) throws Exception {
        envoyer(session, methode, url, "").andExpect(status().is(code));
    }

    @Test
    void chaqueEspaceNAccepteQueSesRoles() throws Exception {
        login("client", "agent@auth-test.example", MOT_DE_PASSE).andExpect(status().isForbidden());
        login("client", "admin@auth-test.example", MOT_DE_PASSE).andExpect(status().isForbidden());
        login("pro", "client@auth-test.example", MOT_DE_PASSE).andExpect(status().isForbidden());
        login("pro", "agent@auth-test.example", "mauvais").andExpect(status().isUnauthorized());
        login("pro", "inconnu@auth-test.example", MOT_DE_PASSE).andExpect(status().isUnauthorized());
    }

    @Test
    void visiteur() throws Exception {
        verifier(null, GET, "/api/catalogue", 200);
        verifier(null, GET, "/api/auth/moi", 204);
        verifier(null, GET, "/api/biens", 401);
        verifier(null, GET, "/api/proprietaires", 401);
        verifier(null, GET, "/api/utilisateurs", 401);
        verifier(null, GET, "/api/profil", 401);
        verifier(new Cookie(COOKIE, "faux.jeton.x"), GET, "/api/biens", 401);
        verifier(new Cookie(COOKIE, "faux.jeton.x"), GET, "/api/catalogue", 200);
    }

    @Test
    void client() throws Exception {
        Cookie client = connecter("client", "client@auth-test.example");
        verifier(client, GET, "/api/biens", 403);
        verifier(client, GET, "/api/proprietaires", 403);
        verifier(client, GET, "/api/utilisateurs", 403);
        verifier(client, GET, "/api/utilisateurs/" + agentId, 403);
        verifier(client, GET, "/api/module-futur", 403);
        String profil = "{\"nom\":\"Nouveau\",\"prenom\":\"P\",\"email\":\"client@auth-test.example\",\"cin\":\"%s\"}";
        envoyer(client, PUT, "/api/profil", profil.formatted("11223344"))
                .andExpect(jsonPath("$.nom", is("Nouveau"))).andExpect(jsonPath("$.cin", is("11223344")));
        // CIN obligatoire pour un client, au bon format, et unique
        envoyer(client, PUT, "/api/profil", "{\"nom\":\"N\",\"prenom\":\"P\",\"email\":\"client@auth-test.example\"}")
                .andExpect(jsonPath("$.fieldErrors.cin").exists());
        envoyer(client, PUT, "/api/profil", profil.formatted("AB123456")).andExpect(jsonPath("$.fieldErrors.cin").exists());
        creer("/api/auth/client/inscription", compte("autre@auth-test.example", null));
        envoyer(client, PUT, "/api/profil", profil.formatted(cin("autre@auth-test.example")))
                .andExpect(jsonPath("$.fieldErrors.cin").exists());
        envoyer(client, PUT, "/api/profil", "{\"nom\":\"N\",\"prenom\":\"P\",\"email\":\"agent@auth-test.example\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void agentEtAdministrateur() throws Exception {
        Cookie agent = connecter("pro", "agent@auth-test.example");
        verifier(agent, GET, "/api/biens", 200);
        verifier(agent, GET, "/api/utilisateurs", 403);
        verifier(agent, DELETE, "/api/biens/999999999", 403);
        verifier(agent, DELETE, "/api/proprietaires/999999999", 403);
        verifier(agent, DELETE, "/api/biens/999999999/photos?url=x", 404);
        verifier(agent, GET, "/api/profil", 200);

        Cookie admin = connecter("pro", "admin@auth-test.example");
        verifier(admin, GET, "/api/utilisateurs", 200);
        verifier(admin, DELETE, "/api/biens/999999999", 404);
        // Date d'embauche obligatoire pour un agent
        envoyer(admin, POST, "/api/utilisateurs", compte("sansdate@auth-test.example", "AGENT")
                .replace(",\"dateEmbauche\":\"2024-01-15\"", ""))
                .andExpect(jsonPath("$.fieldErrors.dateEmbauche").exists());
        envoyer(admin, POST, "/api/utilisateurs", compte("futur@auth-test.example", "AGENT")
                .replace("2024-01-15", "2999-01-01"))
                .andExpect(jsonPath("$.fieldErrors.dateEmbauche").exists());
        envoyer(admin, GET, "/api/utilisateurs/" + agentId, "").andExpect(jsonPath("$.dateEmbauche", is("2024-01-15")));
    }

    @Test
    void directeurEnLectureSeule() throws Exception {
        login("client", "directeur@auth-test.example", MOT_DE_PASSE).andExpect(status().isForbidden());
        Cookie directeur = connecter("pro", "directeur@auth-test.example");
        for (String url : new String[] {"/api/biens", "/api/proprietaires", "/api/clients", "/api/visites",
                "/api/contrats", "/api/paiements", "/api/paiements/journal", "/api/utilisateurs"}) {
            verifier(directeur, GET, url, 200);
        }
        verifier(directeur, GET, "/api/mon-espace/visites", 403);
        verifier(directeur, POST, "/api/biens", 403);
        verifier(directeur, POST, "/api/visites", 403);
        verifier(directeur, POST, "/api/utilisateurs", 403);
        verifier(directeur, DELETE, "/api/biens/999999999", 403);
        verifier(directeur, PATCH, "/api/biens/999999999/statut", 403);
        verifier(directeur, GET, "/api/profil", 200);
    }

    @Test
    void desactivationDeconnexionEtMotDePasseInvalidentLaSession() throws Exception {
        Cookie admin = connecter("pro", "admin@auth-test.example");
        String urlAgent = "/api/utilisateurs/" + agentId;

        Cookie agent = connecter("pro", "agent@auth-test.example");
        verifier(admin, PATCH, urlAgent + "/desactivation", 200);
        verifier(agent, GET, "/api/biens", 401);
        login("pro", "agent@auth-test.example", MOT_DE_PASSE).andExpect(status().isForbidden());
        verifier(admin, PATCH, urlAgent + "/activation", 200);

        verifier(agent, POST, "/api/auth/logout", 204);
        verifier(agent, GET, "/api/biens", 401);

        agent = connecter("pro", "agent@auth-test.example");
        verifier(admin, PATCH, urlAgent + "/reinitialisation-mot-de-passe", 200);
        verifier(agent, GET, "/api/biens", 401);
    }

    // L'administrateur ne choisit pas le mot de passe d'un compte : il le réinitialise à 12345678
    @Test
    void reinitialisationDuMotDePasseParLAdministrateur() throws Exception {
        String reponse = login("pro", "admin@auth-test.example", MOT_DE_PASSE).andReturn().getResponse().getContentAsString();
        int adminId = JsonPath.read(reponse, "$.id");
        Cookie admin = connecter("pro", "admin@auth-test.example");
        String urlAgent = "/api/utilisateurs/" + agentId;

        // Un mot de passe envoyé avec la modification du compte est ignoré
        envoyer(admin, PUT, urlAgent, compte("agent@auth-test.example", "AGENT").replace(MOT_DE_PASSE, "autremotdepasse"))
                .andExpect(status().isOk());
        login("pro", "agent@auth-test.example", MOT_DE_PASSE).andExpect(status().isOk());

        verifier(admin, PATCH, urlAgent + "/reinitialisation-mot-de-passe", 200);
        login("pro", "agent@auth-test.example", MOT_DE_PASSE).andExpect(status().isUnauthorized());
        Cookie agent = login("pro", "agent@auth-test.example", "12345678").andExpect(status().isOk())
                .andReturn().getResponse().getCookie(COOKIE);
        verifier(admin, PATCH, "/api/utilisateurs/" + adminId + "/reinitialisation-mot-de-passe", 409);
        verifier(admin, PATCH, "/api/utilisateurs/999999999/reinitialisation-mot-de-passe", 404);
        verifier(agent, PATCH, urlAgent + "/reinitialisation-mot-de-passe", 403);
    }

    // Le titulaire du compte change lui-même son mot de passe, quel que soit son rôle
    @Test
    void changementDeSonMotDePasse() throws Exception {
        Cookie agent = connecter("pro", "agent@auth-test.example");
        Cookie autreSession = connecter("pro", "agent@auth-test.example");
        envoyer(agent, PUT, "/api/profil/mot-de-passe", "{\"motDePasseActuel\":\"faux\",\"motDePasse\":\"nouveaumdp1\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.motDePasseActuel").exists());
        envoyer(agent, PUT, "/api/profil/mot-de-passe", "{\"motDePasseActuel\":\"" + MOT_DE_PASSE + "\",\"motDePasse\":\"court\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.motDePasse").exists());
        Cookie nouvelle = envoyer(agent, PUT, "/api/profil/mot-de-passe",
                "{\"motDePasseActuel\":\"" + MOT_DE_PASSE + "\",\"motDePasse\":\"nouveaumdp1\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getCookie(COOKIE);
        // La session courante continue avec le nouveau cookie ; les autres sont fermées
        verifier(nouvelle, GET, "/api/biens", 200);
        verifier(autreSession, GET, "/api/biens", 401);
        login("pro", "agent@auth-test.example", "nouveaumdp1").andExpect(status().isOk());
        // Profil d'un agent : modifiable par lui-même
        envoyer(nouvelle, PUT, "/api/profil", "{\"nom\":\"Renomme\",\"prenom\":\"P\",\"email\":\"agent@auth-test.example\"}")
                .andExpect(jsonPath("$.nom", is("Renomme"))).andExpect(jsonPath("$.role", is("AGENT")));
    }

    @Test
    void gestionDesRoles() throws Exception {
        String reponse = login("pro", "admin@auth-test.example", MOT_DE_PASSE).andReturn().getResponse().getContentAsString();
        int adminId = JsonPath.read(reponse, "$.id");
        Cookie admin = connecter("pro", "admin@auth-test.example");
        envoyer(admin, PUT, "/api/utilisateurs/" + agentId, compte("agent@auth-test.example", "ADMIN"))
                .andExpect(jsonPath("$.role", is("ADMIN")));
        envoyer(admin, PUT, "/api/utilisateurs/" + agentId, compte("agent@auth-test.example", "CLIENT"))
                .andExpect(status().isConflict());
        envoyer(admin, PUT, "/api/utilisateurs/" + adminId, compte("admin@auth-test.example", "AGENT"))
                .andExpect(status().isConflict());
        verifier(admin, PATCH, "/api/utilisateurs/" + adminId + "/desactivation", 409);
    }

    @Test
    void inscription() throws Exception {
        String url = "/api/auth/client/inscription";
        // Le rôle envoyé par un visiteur est ignoré
        envoyer(null, POST, url, compte("pirate@auth-test.example", "ADMIN").replace("}", ",\"cin\":\"55667788\"}"))
                .andExpect(jsonPath("$.role", is("CLIENT")));
        envoyer(null, POST, url, compte("client@auth-test.example", null)).andExpect(status().isConflict());
        envoyer(null, POST, url, compte("court@auth-test.example", null).replace(MOT_DE_PASSE, "court"))
                .andExpect(jsonPath("$.fieldErrors.motDePasse").exists());
        // CIN : exactement 8 chiffres, obligatoire, unique
        for (String invalide : new String[] {"1234567", "123456789", "AB123456", "1234 567"}) {
            envoyer(null, POST, url, compte("cin@auth-test.example", null).replace(cin("cin@auth-test.example"), invalide))
                    .andExpect(jsonPath("$.fieldErrors.cin").exists());
        }
        envoyer(null, POST, url, compte("sanscin@auth-test.example", "ADMIN").replace(",\"role\":\"ADMIN\"", ""))
                .andExpect(jsonPath("$.fieldErrors.cin").exists());
        envoyer(null, POST, url, compte("double@auth-test.example", null)
                .replace(cin("double@auth-test.example"), cin("client@auth-test.example")))
                .andExpect(jsonPath("$.fieldErrors.cin").exists());
    }

    @Test
    void csrfObligatoire() throws Exception {
        mvc.perform(request(POST, "/api/auth/logout").cookie(connecter("pro", "agent@auth-test.example")))
                .andExpect(status().isForbidden());
    }

    @Test
    void catalogueSansDonneesPrivees() throws Exception {
        long proprietaire = creerProprietaire("Zztest", "99999901");
        long id = creer("/api/biens", bienJson(proprietaire, "VilleDeTest", "\"typeOffre\":\"VENTE\",\"prixVente\":1000"));
        envoyer(null, GET, "/api/catalogue?ville=VilleDeTest&sort=proprietaire.nom", "")
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].proprietaire").doesNotExist())
                .andExpect(jsonPath("$.content[0].adresse").doesNotExist());
        envoyer(null, GET, "/api/catalogue/villes", "").andExpect(jsonPath("$", hasItem("VilleDeTest")));
        appeler(PATCH, "/api/biens/" + id + "/statut", "{\"statut\":\"RETIRE\"}").andExpect(status().isOk());
        verifier(null, GET, "/api/catalogue/" + id, 404);
        envoyer(null, GET, "/api/catalogue?ville=VilleDeTest&statut=RETIRE", "")
                .andExpect(jsonPath("$.totalElements", is(0)));
    }
}
