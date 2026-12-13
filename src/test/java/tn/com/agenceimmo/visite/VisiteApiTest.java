package tn.com.agenceimmo.visite;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.ResultActions;
import tn.com.agenceimmo.ApiTest;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class VisiteApiTest extends ApiTest {

    // Un jour ouvré dans le futur, à 10 h : tous les créneaux des tests sont pris ce jour-là
    private static final LocalDateTime DIX_HEURES = LocalDate.now().plusDays(7).atTime(10, 0);

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    private long agent;
    private long autreAgent;
    private long client;
    private long autreClient;
    private long bien;
    private long autreBien;

    @BeforeEach
    void preparer() throws Exception {
        agent = creerAgent("agent@visite-test.example");
        autreAgent = creerAgent("autre-agent@visite-test.example");
        client = creerClient("client@visite-test.example");
        autreClient = creerClient("autre-client@visite-test.example");
        long proprietaire = creerProprietaire("Zzvisite", "99999903");
        bien = creer("/api/biens", bienJson(proprietaire, "VilleVisite", "\"typeOffre\":\"VENTE\",\"prixVente\":350000"));
        autreBien = creer("/api/biens", bienJson(proprietaire, "VilleVisite", "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900"));
    }

    private long creerAgent(String email) throws Exception {
        return creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"%s","motDePasse":"motdepasse1","role":"AGENT","dateEmbauche":"2024-01-15"}"""
                .formatted(email));
    }

    private long creerClient(String email) throws Exception {
        return creer("/api/auth/client/inscription", """
                {"nom":"Client","prenom":"Test","email":"%s","motDePasse":"motdepasse1","cin":"%s"}"""
                .formatted(email, cin(email)));
    }

    // Requête envoyée par un utilisateur précis, comme après une vraie connexion
    private ResultActions en(long id, RoleUtilisateur role, HttpMethod methode, String url, String json)
            throws Exception {
        var connecte = UsernamePasswordAuthenticationToken.authenticated(new UtilisateurConnecte(id, role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role));
        return mvc.perform(request(methode, url).with(authentication(connecte)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions parAgent(HttpMethod methode, String url, String json) throws Exception {
        return en(agent, RoleUtilisateur.AGENT, methode, url, json);
    }

    private ResultActions parClient(HttpMethod methode, String url, String json) throws Exception {
        return en(client, RoleUtilisateur.CLIENT, methode, url, json);
    }

    private static long id(ResultActions resultat) throws Exception {
        return ((Number) JsonPath.read(resultat.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String demande(long bien, LocalDateTime date) {
        return """
                {"bienId":%d,"dateHeure":"%s","message":"Disponible le matin"}""".formatted(bien, date);
    }

    private static String visite(long bien, long client, LocalDateTime date) {
        return """
                {"bienId":%d,"clientId":%d,"dateHeure":"%s","dureeMinutes":45}""".formatted(bien, client, date);
    }

    private long demander(long bien, LocalDateTime date) throws Exception {
        return id(parClient(POST, "/api/mon-espace/visites", demande(bien, date)).andExpect(status().isCreated()));
    }

    private long planifier(long bien, LocalDateTime date) throws Exception {
        return id(parAgent(POST, "/api/visites", visite(bien, client, date)).andExpect(status().isCreated()));
    }

    // Parcours complet : le client demande, un agent confirme sur un autre créneau, le client voit la visite planifiée
    @Test
    void demandeDuClientConfirmeeParUnAgent() throws Exception {
        long demande = id(parClient(POST, "/api/mon-espace/visites", demande(bien, DIX_HEURES))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("DEMANDEE")))
                .andExpect(jsonPath("$.demandeeParClient", is(true)))
                .andExpect(jsonPath("$.agent", nullValue()))
                .andExpect(jsonPath("$.dureeMinutes", is(45)))
                .andExpect(jsonPath("$.messageClient", is("Disponible le matin"))));

        // Tout agent voit les demandes en attente
        en(autreAgent, RoleUtilisateur.AGENT, GET, "/api/visites?statut=DEMANDEE&clientId=" + client, "")
                .andExpect(jsonPath("$.content[*].id", contains((int) demande)));

        parAgent(PATCH, "/api/visites/" + demande + "/confirmation",
                "{\"dateHeure\":\"" + DIX_HEURES.plusHours(4) + "\",\"dureeMinutes\":60}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("PLANIFIEE")))
                .andExpect(jsonPath("$.agent.id", is((int) agent)))
                .andExpect(jsonPath("$.dureeMinutes", is(60)));

        parClient(GET, "/api/mon-espace/visites/" + demande, "")
                .andExpect(jsonPath("$.statut", is("PLANIFIEE")))
                .andExpect(jsonPath("$.agent.nomComplet", is("Test Agent")))
                .andExpect(jsonPath("$.dateHeure", startsWith(DIX_HEURES.plusHours(4).toLocalDate().toString())));
        // Une fois confirmée, la visite appartient à son agent : l'autre agent ne la voit plus
        en(autreAgent, RoleUtilisateur.AGENT, GET, "/api/visites/" + demande, "").andExpect(status().isForbidden());
        parClient(PATCH, "/api/visites/" + demande + "/confirmation", "{}").andExpect(status().isForbidden());
    }

    @Test
    void reglesDeLaDemande() throws Exception {
        // RG-V4
        parClient(POST, "/api/mon-espace/visites", demande(bien, LocalDateTime.now().minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dateHeure", is("La date doit être dans le futur")));
        // Une seule visite en cours par client et par bien
        demander(bien, DIX_HEURES);
        parClient(POST, "/api/mon-espace/visites", demande(bien, DIX_HEURES.plusDays(1)))
                .andExpect(status().isConflict());
        // Un autre client peut demander le même créneau : rien n'est réservé tant que l'agence n'a pas confirmé
        en(autreClient, RoleUtilisateur.CLIENT, POST, "/api/mon-espace/visites", demande(bien, DIX_HEURES))
                .andExpect(status().isCreated());
        // RG-V1
        appeler(PATCH, "/api/biens/" + autreBien + "/statut", "{\"statut\":\"RESERVE\"}").andExpect(status().isOk());
        parClient(POST, "/api/mon-espace/visites", demande(autreBien, DIX_HEURES))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("n'est plus disponible")));
    }

    // Le client ne voit que ses visites, sans le compte rendu interne de l'agent
    @Test
    void cloisonnementDeLEspaceClient() throws Exception {
        long visite = planifier(bien, DIX_HEURES);
        parAgent(PATCH, "/api/visites/" + visite + "/commentaire", "{\"commentaire\":\"Budget trop juste\"}")
                .andExpect(jsonPath("$.commentaire", is("Budget trop juste")));

        parClient(GET, "/api/mon-espace/visites", "")
                .andExpect(jsonPath("$.content[*].id", contains((int) visite)))
                .andExpect(jsonPath("$.content[0].commentaire", nullValue()));
        en(autreClient, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/visites/" + visite, "")
                .andExpect(status().isNotFound());
        en(autreClient, RoleUtilisateur.CLIENT, PATCH, "/api/mon-espace/visites/" + visite + "/annulation",
                "{\"motif\":\"Non\"}").andExpect(status().isNotFound());
        parClient(GET, "/api/visites", "").andExpect(status().isForbidden());
        parAgent(GET, "/api/mon-espace/visites", "").andExpect(status().isForbidden());
    }

    @Test
    void modificationEtAnnulationParLeClient() throws Exception {
        long demande = demander(bien, DIX_HEURES);
        parClient(PUT, "/api/mon-espace/visites/" + demande, demande(bien, DIX_HEURES.plusDays(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateHeure", startsWith(DIX_HEURES.plusDays(1).toLocalDate().toString())));
        // Le bien d'une demande ne change pas
        parClient(PUT, "/api/mon-espace/visites/" + demande, demande(autreBien, DIX_HEURES))
                .andExpect(status().isConflict());
        // Motif obligatoire
        parClient(PATCH, "/api/mon-espace/visites/" + demande + "/annulation", "{\"motif\":\" \"}")
                .andExpect(status().isBadRequest());

        // Une visite planifiée s'annule aussi, mais ne se modifie plus
        long planifiee = planifier(autreBien, DIX_HEURES);
        parClient(PUT, "/api/mon-espace/visites/" + planifiee, demande(autreBien, DIX_HEURES.plusDays(2)))
                .andExpect(status().isConflict());
        parClient(PATCH, "/api/mon-espace/visites/" + planifiee + "/annulation", "{\"motif\":\"Empêchement\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("ANNULEE")))
                .andExpect(jsonPath("$.annuleeParClient", is(true)))
                .andExpect(jsonPath("$.motifAnnulation", is("Empêchement")));
        parClient(PATCH, "/api/mon-espace/visites/" + planifiee + "/annulation", "{\"motif\":\"Encore\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void refusDUneDemande() throws Exception {
        long demande = demander(bien, DIX_HEURES);
        parAgent(PATCH, "/api/visites/" + demande + "/refus", "{}").andExpect(status().isBadRequest());
        parAgent(PATCH, "/api/visites/" + demande + "/refus", "{\"motif\":\"Le propriétaire est absent cette semaine\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("REFUSEE")));
        // RG-V5 : statut définitif
        parAgent(PATCH, "/api/visites/" + demande + "/confirmation", "{\"dateHeure\":\"" + DIX_HEURES + "\"}")
                .andExpect(status().isConflict());
        parClient(PUT, "/api/mon-espace/visites/" + demande, demande(bien, DIX_HEURES)).andExpect(status().isConflict());
        parClient(GET, "/api/mon-espace/visites/" + demande, "")
                .andExpect(jsonPath("$.motifRefus", is("Le propriétaire est absent cette semaine")));
        // Le client peut redemander ce bien
        demander(bien, DIX_HEURES.plusDays(1));
    }

    // RG-V2 et RG-V3
    @Test
    void conflitsDHoraires() throws Exception {
        planifier(bien, DIX_HEURES); // 10:00 - 10:45
        // Même agent, autre bien, créneau qui chevauche
        parAgent(POST, "/api/visites", visite(autreBien, client, DIX_HEURES.plusMinutes(30)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", startsWith("L'agent Test Agent a déjà une visite le")))
                .andExpect(jsonPath("$.message", endsWith("entre 10:00 et 10:45.")));
        // Même bien, autre agent
        en(autreAgent, RoleUtilisateur.AGENT, POST, "/api/visites", visite(bien, autreClient, DIX_HEURES.plusMinutes(15)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", startsWith("Le bien ")));
        // Le client voit tout de suite que le créneau du bien est pris
        en(autreClient, RoleUtilisateur.CLIENT, POST, "/api/mon-espace/visites", demande(bien, DIX_HEURES.plusMinutes(20)))
                .andExpect(status().isConflict());
        // Créneaux bout à bout : pas de chevauchement
        planifier(autreBien, DIX_HEURES.plusMinutes(45));
        // Une demande confirmée sur un créneau déjà pris par l'agent est refusée
        long demande = id(en(autreClient, RoleUtilisateur.CLIENT, POST, "/api/mon-espace/visites",
                demande(bien, DIX_HEURES.plusHours(2))).andExpect(status().isCreated()));
        parAgent(PATCH, "/api/visites/" + demande + "/confirmation", "{\"dateHeure\":\"" + DIX_HEURES.plusMinutes(50) + "\"}")
                .andExpect(status().isConflict());
    }

    // Section 3.6 : l'agent gère ses visites ; l'administrateur toutes, en désignant l'agent
    @Test
    void droitsDesAgentsEtDeLAdministrateur() throws Exception {
        long visite = planifier(bien, DIX_HEURES);
        en(autreAgent, RoleUtilisateur.AGENT, PATCH, "/api/visites/" + visite + "/annulation", "{\"motif\":\"x\"}")
                .andExpect(status().isForbidden());
        en(autreAgent, RoleUtilisateur.AGENT, GET, "/api/visites?bienId=" + bien, "")
                .andExpect(jsonPath("$.totalElements", is(0)));
        // Un agent ne planifie pas pour un autre agent
        parAgent(POST, "/api/visites", visite(autreBien, client, DIX_HEURES).replace("{", "{\"agentId\":" + autreAgent + ","))
                .andExpect(status().isForbidden());

        // L'administrateur doit désigner l'agent
        en(-1, RoleUtilisateur.ADMIN, POST, "/api/visites", visite(autreBien, client, DIX_HEURES))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.agentId", notNullValue()));
        en(-1, RoleUtilisateur.ADMIN, POST, "/api/visites",
                visite(autreBien, client, DIX_HEURES).replace("{", "{\"agentId\":" + autreAgent + ","))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.agent.id", is((int) autreAgent)));
        en(-1, RoleUtilisateur.ADMIN, GET, "/api/visites?bienId=" + bien, "").andExpect(jsonPath("$.totalElements", is(1)));

        // Un agent désactivé ne reçoit plus de visite
        en(-1, RoleUtilisateur.ADMIN, PATCH, "/api/utilisateurs/" + autreAgent + "/desactivation", "")
                .andExpect(status().isOk());
        en(-1, RoleUtilisateur.ADMIN, POST, "/api/visites",
                visite(bien, client, DIX_HEURES.plusHours(3)).replace("{", "{\"agentId\":" + autreAgent + ","))
                .andExpect(status().isConflict());
    }

    // RG-V5, RG-V6 et RG-V7
    @Test
    void clotureEtHistorique() throws Exception {
        long visite = planifier(bien, DIX_HEURES);
        String cloture = "{\"interesse\":true,\"commentaire\":\"Très intéressé, revient avec son épouse\"}";
        parAgent(PATCH, "/api/visites/" + visite + "/cloture", cloture).andExpect(status().isConflict());

        // Le créneau est passé (modifié directement en base, puis relu)
        entityManager.flush();
        jdbc.update("update visite set date_heure = ? where id = ?", LocalDateTime.now().minusHours(2), visite);
        entityManager.clear();
        parAgent(PATCH, "/api/visites/" + visite + "/cloture", cloture)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("EFFECTUEE")))
                .andExpect(jsonPath("$.interesse", is(true)));
        parAgent(PATCH, "/api/visites/" + visite + "/annulation", "{\"motif\":\"Trop tard\"}")
                .andExpect(status().isConflict());
        parAgent(PUT, "/api/visites/" + visite, visite(bien, client, DIX_HEURES)).andExpect(status().isConflict());
        parAgent(DELETE, "/api/visites/" + visite, "").andExpect(status().isConflict());
        parAgent(PATCH, "/api/visites/" + visite + "/commentaire", "{\"commentaire\":\"Offre attendue\"}")
                .andExpect(jsonPath("$.commentaire", is("Offre attendue")));
        parAgent(GET, "/api/visites/bien/" + bien, "").andExpect(jsonPath("$[*].id", contains((int) visite)));
    }

    @Test
    void reprogrammationEtSuppression() throws Exception {
        long visite = planifier(bien, DIX_HEURES);
        parAgent(PUT, "/api/visites/" + visite, visite(bien, client, DIX_HEURES.plusMinutes(30)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateHeure", endsWith("10:30:00")));
        // Une visite planifiée par l'agence se supprime ; une demande du client confirmée, non
        parAgent(DELETE, "/api/visites/" + visite, "").andExpect(status().isNoContent());
        long demande = demander(bien, DIX_HEURES);
        parAgent(PATCH, "/api/visites/" + demande + "/confirmation", "{\"dateHeure\":\"" + DIX_HEURES + "\"}")
                .andExpect(status().isOk());
        parAgent(DELETE, "/api/visites/" + demande, "").andExpect(status().isConflict());
    }

    // RG-B6 : un bien qui a des visites est retiré au lieu d'être supprimé, même s'il l'était déjà
    @Test
    void bienVisiteRetireAuLieuDEtreSupprime() throws Exception {
        demander(bien, DIX_HEURES);
        appeler(DELETE, "/api/biens/" + bien).andExpect(status().isNoContent());
        appeler(GET, "/api/biens/" + bien).andExpect(jsonPath("$.statut", is("RETIRE")));
        appeler(DELETE, "/api/biens/" + bien).andExpect(status().isNoContent());
        appeler(GET, "/api/biens/" + bien).andExpect(jsonPath("$.statut", is("RETIRE")));
    }
}
