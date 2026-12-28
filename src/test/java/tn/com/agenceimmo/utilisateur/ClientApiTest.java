package tn.com.agenceimmo.utilisateur;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.ResultActions;
import tn.com.agenceimmo.ApiTest;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClientApiTest extends ApiTest {

    private static final String URL = "/api/clients";
    private static final String EMAIL = "client@client-test.example";

    private long agent;

    @BeforeEach
    void creerAgent() throws Exception {
        agent = creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"agent@client-test.example","motDePasse":"motdepasse1",
                 "role":"AGENT","dateEmbauche":"2024-01-15"}""");
    }

    private ResultActions enTantQue(RoleUtilisateur role, HttpMethod methode, String url, String json) throws Exception {
        var connecte = UsernamePasswordAuthenticationToken.authenticated(new UtilisateurConnecte(agent, role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role));
        return mvc.perform(request(methode, url).with(authentication(connecte)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions parAgent(HttpMethod methode, String url, String json) throws Exception {
        return enTantQue(RoleUtilisateur.AGENT, methode, url, json);
    }

    private String client(String email, String cin) {
        return """
                {"nom":"Zzclient","prenom":"Test","email":"%s","telephone":"22 123 456","cin":"%s",
                 "motDePasse":"motdepasse1"}""".formatted(email, cin);
    }

    private long creerClient(String email) throws Exception {
        String reponse = parAgent(POST, URL, client(email, cin(email))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
    }

    private long creerBien() throws Exception {
        long proprietaire = creerProprietaire("Zzclient", "99999903");
        return creer("/api/biens", bienJson(proprietaire, "VilleClient", "\"typeOffre\":\"VENTE\",\"prixVente\":1000"));
    }

    @Test
    void unAgentCreeConsulteEtModifie() throws Exception {
        long id = creerClient(EMAIL);
        parAgent(GET, URL + "/" + id, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("CLIENT"))).andExpect(jsonPath("$.actif", is(true)))
                .andExpect(jsonPath("$.cin", is(cin(EMAIL)))).andExpect(jsonPath("$.motDePasse").doesNotExist());
        // Le client peut se connecter avec le mot de passe initial
        appeler(POST, "/api/auth/client/login", "{\"email\":\"" + EMAIL + "\",\"motDePasse\":\"motdepasse1\"}")
                .andExpect(status().isOk());

        parAgent(PUT, URL + "/" + id, client("nouveau@client-test.example", "12344321").replace("Zzclient", "Zznouveau"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nom", is("Zznouveau")));
        parAgent(GET, URL + "?q=zznouveau", "").andExpect(jsonPath("$.content[*].id", contains((int) id)));
    }

    @Test
    void donneesInvalidesOuDejaUtilisees() throws Exception {
        long id = creerClient(EMAIL);
        parAgent(POST, URL, "{\"email\":\"x\",\"cin\":\"12\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("nom", "prenom", "email", "cin")));
        parAgent(POST, URL, client("court@client-test.example", "12344321").replace("motdepasse1", "court"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.motDePasse").exists());
        parAgent(POST, URL, client(EMAIL, "12344321")).andExpect(status().isConflict());
        parAgent(POST, URL, client("autre@client-test.example", cin(EMAIL)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.cin").exists());
        // Une modification qui garde ses propres email et CIN est acceptée
        parAgent(PUT, URL + "/" + id, client(EMAIL, cin(EMAIL))).andExpect(status().isOk());
    }

    // Un agent ne doit pas pouvoir lire ou modifier un compte professionnel en passant par /api/clients
    @Test
    void unComptePasClientEstIntrouvable() throws Exception {
        String url = URL + "/" + agent;
        parAgent(GET, url, "").andExpect(status().isNotFound());
        parAgent(PUT, url, client("vole@client-test.example", "12344321")).andExpect(status().isNotFound());
        appeler(DELETE, url).andExpect(status().isNotFound());
        appeler(GET, "/api/utilisateurs/" + agent).andExpect(jsonPath("$.email", is("agent@client-test.example")));
    }

    @Test
    void droitsParRole() throws Exception {
        long id = creerClient(EMAIL);
        String url = URL + "/" + id;
        parAgent(DELETE, url, "").andExpect(status().isForbidden());
        enTantQue(RoleUtilisateur.DIRECTEUR, GET, url, "").andExpect(status().isOk());
        enTantQue(RoleUtilisateur.DIRECTEUR, POST, URL, client("d@client-test.example", "12344321"))
                .andExpect(status().isForbidden());
        enTantQue(RoleUtilisateur.DIRECTEUR, PUT, url, client(EMAIL, cin(EMAIL))).andExpect(status().isForbidden());
        enTantQue(RoleUtilisateur.DIRECTEUR, DELETE, url, "").andExpect(status().isForbidden());
        enTantQue(RoleUtilisateur.CLIENT, GET, url, "").andExpect(status().isForbidden());
    }

    @Test
    void suppressionSansHistorique() throws Exception {
        long id = creerClient(EMAIL);
        appeler(DELETE, URL + "/" + id).andExpect(status().isNoContent());
        appeler(GET, URL + "/" + id).andExpect(status().isNotFound());
    }

    @Test
    void desactivationSiVisite() throws Exception {
        long id = creerClient(EMAIL);
        String date = LocalDateTime.now().plusDays(3).truncatedTo(ChronoUnit.SECONDS).toString();
        parAgent(POST, "/api/visites", "{\"bienId\":%d,\"clientId\":%d,\"dateHeure\":\"%s\"}"
                .formatted(creerBien(), id, date)).andExpect(status().isCreated());
        parAgent(GET, "/api/visites?clientId=" + id, "").andExpect(jsonPath("$.totalElements", is(1)));
        verifierDesactivation(id);
    }

    @Test
    void desactivationSiContrat() throws Exception {
        long id = creerClient(EMAIL);
        parAgent(POST, "/api/contrats", """
                {"type":"VENTE","bienId":%d,"clientId":%d,"prixConvenu":1000,"modePaiement":"COMPTANT"}"""
                .formatted(creerBien(), id)).andExpect(status().isCreated());
        parAgent(GET, "/api/contrats?clientId=" + id, "").andExpect(jsonPath("$.totalElements", is(1)));
        verifierDesactivation(id);
    }

    private void verifierDesactivation(long id) throws Exception {
        appeler(DELETE, URL + "/" + id).andExpect(status().isNoContent());
        appeler(GET, URL + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.actif", is(false)));
    }
}
