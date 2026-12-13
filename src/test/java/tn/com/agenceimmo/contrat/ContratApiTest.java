package tn.com.agenceimmo.contrat;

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

import java.time.LocalDate;
import java.time.YearMonth;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContratApiTest extends ApiTest {

    private static final LocalDate AUJOURD_HUI = LocalDate.now();

    private long agent;
    private long client;
    private long bienVente;
    private long bienLocation;

    @BeforeEach
    void preparer() throws Exception {
        agent = creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"agent@contrat-test.example","motDePasse":"motdepasse1",
                 "role":"AGENT","dateEmbauche":"2024-01-15"}""");
        client = creerClient("client@contrat-test.example");
        long proprietaire = creerProprietaire("Zzcontrat", "99999902");
        bienVente = creer("/api/biens", bienJson(proprietaire, "VilleContrat", "\"typeOffre\":\"VENTE\",\"prixVente\":350000"));
        bienLocation = creer("/api/biens", bienJson(proprietaire, "VilleContrat", "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900.500"));
    }

    private long creerClient(String email) throws Exception {
        return creer("/api/auth/client/inscription", """
                {"nom":"Client","prenom":"Test","email":"%s","motDePasse":"motdepasse1","cin":"%s"}"""
                .formatted(email, cin(email)));
    }

    private String vente(long bien) {
        return """
                {"type":"VENTE","bienId":%d,"clientId":%d,"prixConvenu":340000,
                 "modePaiement":"CREDIT_BANCAIRE"}""".formatted(bien, client);
    }

    // Bail de 12 mois commencé il y a 2 mois : 12 échéances, dont 2 ou 3 déjà dues
    private String location(long bien) {
        LocalDate debut = YearMonth.from(AUJOURD_HUI).minusMonths(2).atDay(1);
        return """
                {"type":"LOCATION","bienId":%d,"clientId":%d,"loyerMensuel":900.500,"caution":1801,
                 "dateDebut":"%s","dateFin":"%s","jourEcheance":5}"""
                .formatted(bien, client, debut, debut.plusYears(1).minusDays(1));
    }

    // Création et modification d'un contrat : par l'agent connecté
    private ResultActions parAgent(HttpMethod methode, String url, String json) throws Exception {
        return appelerEnTantQue(agent, RoleUtilisateur.AGENT, methode, url, json);
    }

    private long creerContrat(String json) throws Exception {
        String reponse = parAgent(POST, "/api/contrats", json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
    }

    private ResultActions activer(long contrat, LocalDate date) throws Exception {
        return appeler(PATCH, "/api/contrats/" + contrat + "/activation", "{\"dateSignature\":\"" + date + "\"}");
    }

    private void statutDuBien(long bien, String statut) throws Exception {
        appeler(GET, "/api/biens/" + bien).andExpect(jsonPath("$.statut", is(statut)));
    }

    // Requête envoyée par un utilisateur précis, comme après une vraie connexion
    private ResultActions appelerEnTantQue(long id, RoleUtilisateur role, HttpMethod methode, String url, String json)
            throws Exception {
        var connecte = UsernamePasswordAuthenticationToken.authenticated(new UtilisateurConnecte(id, role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role));
        return mvc.perform(request(methode, url).with(authentication(connecte)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void creationEnBrouillonAvecNumeroEtCommission() throws Exception {
        long vente = creerContrat(vente(bienVente));
        appeler(GET, "/api/contrats/" + vente)
                .andExpect(jsonPath("$.numero", matchesPattern("CTR-\\d{4}-\\d{5}")))
                .andExpect(jsonPath("$.statut", is("BROUILLON")))
                .andExpect(jsonPath("$.type", is("VENTE")))
                .andExpect(jsonPath("$.commissionAgence", is(10200.0))) // 3 % de 340 000
                .andExpect(jsonPath("$.proprietaire.nomComplet", is("Leila Zzcontrat")))
                .andExpect(jsonPath("$.client.id", is((int) client)))
                .andExpect(jsonPath("$.loyerMensuel", nullValue()));
        appeler(GET, "/api/contrats/" + creerContrat(location(bienLocation)))
                .andExpect(jsonPath("$.dureeMois", is(12)))
                .andExpect(jsonPath("$.commissionAgence", is(900.5))); // un mois de loyer
        // Un brouillon ne change pas le statut du bien
        statutDuBien(bienVente, "DISPONIBLE");
    }

    // Personne n'établit un contrat au nom d'un autre : l'agent est toujours celui qui est connecté
    @Test
    void contratEtabliParLAgentConnecte() throws Exception {
        long autreAgent = creer("/api/utilisateurs", """
                {"nom":"Autre","prenom":"Agent","email":"autre-agent@contrat-test.example","motDePasse":"motdepasse1",
                 "role":"AGENT","dateEmbauche":"2024-01-15"}""");
        // Un agentId envoyé est ignoré
        String json = vente(bienVente).replace("{", "{\"agentId\":" + autreAgent + ",");
        String reponse = parAgent(POST, "/api/contrats", json).andExpect(status().isCreated())
                .andExpect(jsonPath("$.agent.id", is((int) agent)))
                .andReturn().getResponse().getContentAsString();
        String url = "/api/contrats/" + ((Number) JsonPath.read(reponse, "$.id")).longValue();
        // Seul l'auteur du brouillon le modifie, et l'agent ne change pas
        appelerEnTantQue(autreAgent, RoleUtilisateur.AGENT, PUT, url, vente(bienVente))
                .andExpect(status().isConflict());
        parAgent(PUT, url, json).andExpect(status().isOk()).andExpect(jsonPath("$.agent.id", is((int) agent)));
        // L'administrateur consulte et gère le cycle de vie, mais n'établit ni ne modifie de contrat
        appeler(POST, "/api/contrats", vente(bienVente)).andExpect(status().isForbidden());
        appeler(PUT, url, vente(bienVente)).andExpect(status().isForbidden());
        appeler(GET, url).andExpect(status().isOk());
    }

    // Choix du client dans le formulaire de contrat
    @Test
    void rechercheDesClients() throws Exception {
        appeler(GET, "/api/clients?q=CLIENT@contrat-test").andExpect(jsonPath("$.content[*].id", contains((int) client)));
        appeler(GET, "/api/clients?q=agent@contrat-test").andExpect(jsonPath("$.totalElements", is(0)));
        appelerEnTantQue(agent, RoleUtilisateur.AGENT, GET, "/api/clients?q=  ", "").andExpect(status().isOk());
    }

    @Test
    void validations() throws Exception {
        parAgent(POST, "/api/contrats", "{\"type\":\"VENTE\",\"bienId\":" + bienVente + ",\"clientId\":" + client
                + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("prixConvenu", "modePaiement")));
        parAgent(POST, "/api/contrats", "{\"type\":\"LOCATION\",\"bienId\":" + bienLocation + ",\"clientId\":"
                + client + ",\"loyerMensuel\":900,\"dateDebut\":\"2027-01-01\","
                + "\"dateFin\":\"2027-01-01\",\"jourEcheance\":5}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.dateFin").exists());
        parAgent(POST, "/api/contrats", location(bienLocation).replace("\"jourEcheance\":5", "\"jourEcheance\":29"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.jourEcheance").exists());
        parAgent(POST, "/api/contrats", vente(bienVente).replace("340000", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.prixConvenu").exists());
        parAgent(POST, "/api/contrats", "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("type", "bienId", "clientId")));
    }

    @Test
    void partiesEtBienCoherents() throws Exception {
        // RG-K2 : le type du contrat suit le type d'offre du bien
        parAgent(POST, "/api/contrats", vente(bienLocation)).andExpect(status().isConflict());
        parAgent(POST, "/api/contrats", vente(999999999)).andExpect(status().isNotFound());
        // Le client doit être un client actif, l'agent un agent actif
        parAgent(POST, "/api/contrats", vente(bienVente).replace("\"clientId\":" + client, "\"clientId\":" + agent))
                .andExpect(status().isConflict());
        changerActivation("desactivation");
        parAgent(POST, "/api/contrats", vente(bienVente)).andExpect(status().isConflict());
        // Un bien retiré du marché n'accepte pas de contrat
        changerActivation("activation");
        appeler(PATCH, "/api/biens/" + bienVente + "/statut", "{\"statut\":\"RETIRE\"}").andExpect(status().isOk());
        parAgent(POST, "/api/contrats", vente(bienVente)).andExpect(status().isConflict());
    }

    // Les opérations de l'administrateur sur un compte ont besoin de son identité (-1 : aucun compte réel)
    private void changerActivation(String action) throws Exception {
        appelerEnTantQue(-1, RoleUtilisateur.ADMIN, PATCH, "/api/utilisateurs/" + client + "/" + action, "")
                .andExpect(status().isOk());
    }

    @Test
    void cycleDeVieDUneVente() throws Exception {
        long contrat = creerContrat(vente(bienVente));
        String url = "/api/contrats/" + contrat;
        activer(contrat, AUJOURD_HUI.plusDays(1)).andExpect(status().isBadRequest());
        activer(contrat, AUJOURD_HUI.minusDays(10)).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("ACTIF")));
        statutDuBien(bienVente, "VENDU"); // RG-K3

        activer(contrat, AUJOURD_HUI).andExpect(status().isConflict());
        parAgent(PUT, url, vente(bienVente)).andExpect(status().isConflict());
        appeler(DELETE, url).andExpect(status().isConflict()); // RG-K7
        appeler(PATCH, url + "/resiliation", "{\"dateResiliation\":\"" + AUJOURD_HUI + "\",\"motif\":\"Test\"}")
                .andExpect(status().isConflict());
        appeler(GET, url + "/echeances").andExpect(status().isConflict());

        appeler(PATCH, url + "/terminaison", "{}").andExpect(status().isBadRequest());
        appeler(PATCH, url + "/terminaison", "{\"dateTransfert\":\"" + AUJOURD_HUI + "\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut", is("TERMINE")))
                .andExpect(jsonPath("$.dateTransfert", is(AUJOURD_HUI.toString())));
        statutDuBien(bienVente, "VENDU");
    }

    @Test
    void cycleDeVieDUneLocationAvecPaiementsPartiels() throws Exception {
        long contrat = creerContrat(location(bienLocation));
        String url = "/api/contrats/" + contrat;
        appeler(GET, url + "/echeances").andExpect(jsonPath("$.echeances", hasSize(0)));

        activer(contrat, AUJOURD_HUI).andExpect(status().isOk());
        statutDuBien(bienLocation, "LOUE"); // RG-K3
        // RG-K5 : une échéance par mois sur toute la durée
        String echeancier = appeler(GET, url + "/echeances")
                .andExpect(jsonPath("$.echeances", hasSize(12)))
                .andExpect(jsonPath("$.totalDu", is(10806.0)))
                // RG-L3 : les échéances déjà passées sont en retard dès la signature
                .andExpect(jsonPath("$.echeances[0].statut", is("EN_RETARD")))
                .andExpect(jsonPath("$.echeances[0].enRetard", is(true)))
                .andExpect(jsonPath("$.echeances[11].statut", is("EN_ATTENTE")))
                .andExpect(jsonPath("$.echeances[0].dateEcheance",
                        is(YearMonth.from(AUJOURD_HUI).minusMonths(2).atDay(5).toString())))
                .andReturn().getResponse().getContentAsString();
        int echeance = JsonPath.read(echeancier, "$.echeances[0].id");
        String payer = "/api/paiements/" + echeance + "/encaissements";

        // RG-L4 à RG-L6 : paiements partiels cumulés, un reçu par encaissement.
        // L'échéance est dépassée : en partie réglée, elle reste en retard (RG-L3)
        appeler(POST, payer, paiement("400")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("EN_RETARD")))
                .andExpect(jsonPath("$.montantPaye", vaut(400)))
                .andExpect(jsonPath("$.resteAPayer", is(500.5)))
                .andExpect(jsonPath("$.encaissements[0].numeroRecu", matchesPattern("REC-\\d{4}-\\d{5}")));
        appeler(POST, payer, paiement("600")).andExpect(status().isConflict());
        appeler(POST, payer, paiement("500.500")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("PAYE")))
                .andExpect(jsonPath("$.enRetard", is(false)))
                .andExpect(jsonPath("$.encaissements", hasSize(2)));
        appeler(POST, payer, paiement("1")).andExpect(status().isConflict());
        appeler(POST, payer, "{\"montant\":0,\"datePaiement\":\"" + AUJOURD_HUI.plusDays(1) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("montant", "datePaiement",
                        "modePaiement")));

        // Avant le terme, le bail se résilie : il ne se termine pas
        appeler(PATCH, url + "/terminaison", "{}").andExpect(status().isConflict());
        appeler(PATCH, url + "/resiliation", "{\"dateResiliation\":\"" + AUJOURD_HUI + "\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.motif").exists());
        appeler(PATCH, url + "/resiliation", "{\"dateResiliation\":\"" + AUJOURD_HUI + "\",\"motif\":\"Départ\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut", is("RESILIE")));
        statutDuBien(bienLocation, "DISPONIBLE"); // RG-K4
        // RG-K9 : seules restent les échéances déjà dues à la date de résiliation
        int dues = AUJOURD_HUI.getDayOfMonth() >= 5 ? 3 : 2;
        appeler(GET, url + "/echeances").andExpect(jsonPath("$.echeances", hasSize(dues)))
                .andExpect(jsonPath("$.totalPaye", is(900.5)));
    }

    private String paiement(String montant) {
        return """
                {"montant":%s,"datePaiement":"%s","modePaiement":"ESPECES"}""".formatted(montant, AUJOURD_HUI);
    }

    @Test
    void unSeulContratActifParBien() throws Exception {
        long premier = creerContrat(location(bienLocation));
        long second = creerContrat(location(bienLocation));
        activer(premier, AUJOURD_HUI).andExpect(status().isOk());
        activer(second, AUJOURD_HUI).andExpect(status().isConflict()); // RG-K1
        parAgent(POST, "/api/contrats", location(bienLocation)).andExpect(status().isConflict());
        // Une fois le premier bail résilié, le bien peut être loué de nouveau
        appeler(PATCH, "/api/contrats/" + premier + "/resiliation",
                "{\"dateResiliation\":\"" + AUJOURD_HUI + "\",\"motif\":\"Départ\"}").andExpect(status().isOk());
        activer(second, AUJOURD_HUI).andExpect(status().isOk());
        // Un client peut avoir plusieurs contrats actifs, sur des biens différents
        activer(creerContrat(vente(bienVente)), AUJOURD_HUI).andExpect(status().isOk());
        appeler(GET, "/api/contrats?clientId=" + client + "&statut=ACTIF")
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void suppressionDUnBrouillonEtHistoriqueDuBien() throws Exception {
        long contrat = creerContrat(vente(bienVente));
        // RG-B6 : un bien qui a un contrat est retiré du marché au lieu d'être supprimé
        appeler(DELETE, "/api/biens/" + bienVente).andExpect(status().isNoContent());
        statutDuBien(bienVente, "RETIRE");
        appeler(DELETE, "/api/contrats/" + contrat).andExpect(status().isNoContent());
        appeler(GET, "/api/contrats/" + contrat).andExpect(status().isNotFound());
    }

    @Test
    void rechercheMulticriteres() throws Exception {
        long vente = creerContrat(vente(bienVente));
        creerContrat(location(bienLocation));
        String url = "/api/contrats?clientId=" + client;
        appeler(GET, url).andExpect(jsonPath("$.totalElements", is(2)));
        appeler(GET, url + "&type=VENTE").andExpect(jsonPath("$.content[*].id", contains((int) vente)));
        appeler(GET, url + "&type=LOCATION&statut=BROUILLON&agentId=" + agent)
                .andExpect(jsonPath("$.content[*].type", contains("LOCATION")));
        appeler(GET, url + "&bienId=" + bienLocation).andExpect(jsonPath("$.totalElements", is(1)));
        appeler(GET, url + "&statut=ACTIF").andExpect(jsonPath("$.totalElements", is(0)));
        appeler(GET, url + "&finProche=true").andExpect(jsonPath("$.totalElements", is(0)));
        appeler(GET, "/api/contrats?type=AUTRE").andExpect(status().isBadRequest());
    }

    @Test
    void espaceClient() throws Exception {
        long brouillon = creerContrat(vente(bienVente));
        long signe = creerContrat(location(bienLocation));
        activer(signe, AUJOURD_HUI).andExpect(status().isOk());
        long autreClient = creerClient("autre@contrat-test.example");

        // Le client ne voit que ses contrats signés, sans la commission
        appelerEnTantQue(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/contrats", "")
                .andExpect(jsonPath("$.content[*].id", contains((int) signe)))
                .andExpect(jsonPath("$.content[0].commissionAgence", nullValue()));
        appelerEnTantQue(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/contrats/" + brouillon, "")
                .andExpect(status().isNotFound());
        appelerEnTantQue(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/contrats/" + signe + "/echeances", "")
                .andExpect(jsonPath("$.echeances", hasSize(12)));
        appelerEnTantQue(autreClient, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/contrats/" + signe, "")
                .andExpect(status().isNotFound());
        // Le back-office reste fermé aux clients
        appelerEnTantQue(client, RoleUtilisateur.CLIENT, GET, "/api/contrats", "").andExpect(status().isForbidden());
        appelerEnTantQue(client, RoleUtilisateur.CLIENT, POST, "/api/paiements/1/encaissements", paiement("1"))
                .andExpect(status().isForbidden());
    }
}
