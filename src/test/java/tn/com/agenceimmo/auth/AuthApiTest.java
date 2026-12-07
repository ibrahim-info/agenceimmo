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
        creer("/api/auth/client/inscription", compte("client@auth-test.example", null));
    }

    private String compte(String email, String role) {
        return """
                {"nom":"Test","prenom":"Compte","email":"%s","motDePasse":"%s"%s}"""
                .formatted(email, MOT_DE_PASSE, role == null ? "" : ",\"role\":\"" + role + "\"");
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
        verifier(null, GET, "/api/mon-espace/profil", 401);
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
        envoyer(client, PUT, "/api/mon-espace/profil", "{\"nom\":\"Nouveau\",\"prenom\":\"P\",\"email\":\"client@auth-test.example\"}")
                .andExpect(jsonPath("$.nom", is("Nouveau"))).andExpect(jsonPath("$.role", is("CLIENT")));
        envoyer(client, PUT, "/api/mon-espace/profil", "{\"nom\":\"N\",\"prenom\":\"P\",\"email\":\"agent@auth-test.example\"}")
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
        verifier(agent, GET, "/api/mon-espace/profil", 403);

        Cookie admin = connecter("pro", "admin@auth-test.example");
        verifier(admin, GET, "/api/utilisateurs", 200);
        verifier(admin, DELETE, "/api/biens/999999999", 404);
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
        envoyer(admin, PUT, urlAgent, compte("agent@auth-test.example", "AGENT")).andExpect(status().isOk());
        verifier(agent, GET, "/api/biens", 401);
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
        envoyer(null, POST, url, compte("pirate@auth-test.example", "ADMIN")).andExpect(jsonPath("$.role", is("CLIENT")));
        envoyer(null, POST, url, compte("client@auth-test.example", null)).andExpect(status().isConflict());
        envoyer(null, POST, url, compte("court@auth-test.example", null).replace(MOT_DE_PASSE, "court"))
                .andExpect(jsonPath("$.fieldErrors.motDePasse").exists());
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
