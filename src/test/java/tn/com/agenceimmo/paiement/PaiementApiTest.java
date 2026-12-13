package tn.com.agenceimmo.paiement;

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
import tn.com.agenceimmo.paiement.service.PaiementService;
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

class PaiementApiTest extends ApiTest {

    private static final LocalDate AUJOURD_HUI = LocalDate.now();

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PaiementService paiementService;

    private long agent;
    private long client;
    private long autreClient;
    private long bienVente;
    private long bienLocation;

    @BeforeEach
    void preparer() throws Exception {
        agent = creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"agent@paiement-test.example","motDePasse":"motdepasse1",
                 "role":"AGENT","dateEmbauche":"2024-01-15"}""");
        client = creerClient("client@paiement-test.example");
        autreClient = creerClient("autre@paiement-test.example");
        long proprietaire = creerProprietaire("Zzpaiement", "99999904");
        bienVente = creer("/api/biens", bienJson(proprietaire, "VillePaiement", "\"typeOffre\":\"VENTE\",\"prixVente\":350000"));
        bienLocation = creer("/api/biens", bienJson(proprietaire, "VillePaiement", "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900.500"));
    }

    private static org.hamcrest.Matcher<Object> auMoins(double minimum) {
        return new org.hamcrest.CustomMatcher<>("montant >= " + minimum) {
            @Override
            public boolean matches(Object valeur) {
                return valeur instanceof Number n && n.doubleValue() >= minimum;
            }
        };
    }

    private long creerClient(String email) throws Exception {
        return creer("/api/auth/client/inscription", """
                {"nom":"Client","prenom":"Test","email":"%s","motDePasse":"motdepasse1","cin":"%s"}"""
                .formatted(email, cin(email)));
    }

    private ResultActions en(long id, RoleUtilisateur role, HttpMethod methode, String url, String json)
            throws Exception {
        var connecte = UsernamePasswordAuthenticationToken.authenticated(new UtilisateurConnecte(id, role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role));
        return mvc.perform(request(methode, url).with(authentication(connecte)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long id(ResultActions resultat, String chemin) throws Exception {
        return ((Number) JsonPath.read(resultat.andReturn().getResponse().getContentAsString(), chemin)).longValue();
    }

    // Contrat établi par l'agent, puis signé aujourd'hui si « signer »
    private long contrat(String json, boolean signer) throws Exception {
        long contrat = id(en(agent, RoleUtilisateur.AGENT, POST, "/api/contrats", json).andExpect(status().isCreated()), "$.id");
        if (signer) {
            appeler(PATCH, "/api/contrats/" + contrat + "/activation", "{\"dateSignature\":\"" + AUJOURD_HUI + "\"}")
                    .andExpect(status().isOk());
        }
        return contrat;
    }

    private long vente(boolean signer) throws Exception {
        return contrat("""
                {"type":"VENTE","bienId":%d,"clientId":%d,"prixConvenu":340000,"modePaiement":"ECHELONNE"}"""
                .formatted(bienVente, client), signer);
    }

    // Bail de 12 mois commencé il y a 2 mois : les premières échéances sont déjà passées
    private long location() throws Exception {
        LocalDate debut = YearMonth.from(AUJOURD_HUI).minusMonths(2).atDay(1);
        return contrat("""
                {"type":"LOCATION","bienId":%d,"clientId":%d,"loyerMensuel":900.500,"dateDebut":"%s","dateFin":"%s",
                 "jourEcheance":5}""".formatted(bienLocation, client, debut, debut.plusYears(1).minusDays(1)), true);
    }

    private static String paiement(String montant) {
        return """
                {"montant":%s,"datePaiement":"%s","modePaiement":"VIREMENT","observation":"Note interne"}"""
                .formatted(montant, AUJOURD_HUI);
    }

    private long premiereEcheance(long contrat) throws Exception {
        return id(appeler(GET, "/api/contrats/" + contrat + "/echeances"), "$.echeances[0].id");
    }

    // Paiements de vente : rattachés au contrat de vente, cumulés jusqu'au prix convenu
    @Test
    void venteAvecPaiementsPartiels() throws Exception {
        long brouillon = vente(false);
        appeler(POST, "/api/contrats/" + brouillon + "/paiements-vente", paiement("1000"))
                .andExpect(status().isConflict());
        appeler(PATCH, "/api/contrats/" + brouillon + "/activation", "{\"dateSignature\":\"" + AUJOURD_HUI + "\"}");
        String url = "/api/contrats/" + brouillon + "/paiements-vente";

        appeler(GET, url).andExpect(jsonPath("$.statut", is("EN_ATTENTE"))).andExpect(jsonPath("$.resteAPayer", vaut(340000.0)));
        appeler(POST, url, paiement("100000")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("PARTIEL")))
                .andExpect(jsonPath("$.totalPaye", vaut(100000.0)))
                .andExpect(jsonPath("$.resteAPayer", vaut(240000.0)))
                .andExpect(jsonPath("$.paiements[0].numeroRecu", matchesPattern("REC-\\d{4}-\\d{5}")));
        appeler(POST, url, paiement("240000.001")).andExpect(status().isConflict());
        appeler(POST, url, paiement("240000")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("PAYE")))
                .andExpect(jsonPath("$.paiements", hasSize(2)));
        appeler(POST, url, paiement("1")).andExpect(status().isConflict());

        appeler(GET, "/api/paiements/journal?type=VENTE&contratId=" + brouillon)
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.content[0].contrat.numero", startsWith("CTR-")))
                .andExpect(jsonPath("$.content[0].mois", nullValue()));
        en(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/contrats/" + brouillon + "/paiements-vente", "")
                .andExpect(jsonPath("$.resteAPayer", vaut(0.0)));
        // Une location ne reçoit pas de paiement de vente
        appeler(POST, "/api/contrats/" + location() + "/paiements-vente", paiement("1")).andExpect(status().isConflict());
    }

    // RG-L3 : statut EN_RETARD calculé à chaque changement et par la tâche nocturne
    @Test
    void retardsImpayesEtProchainesEcheances() throws Exception {
        long contrat = location();
        appeler(GET, "/api/paiements/impayes?contratId=" + contrat)
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.content[0].statut", is("EN_RETARD")))
                .andExpect(jsonPath("$.content[0].dateEcheance", is(YearMonth.from(AUJOURD_HUI).minusMonths(2).atDay(5).toString())))
                .andExpect(jsonPath("$.content[0].contrat.client.id", is((int) client)));

        // Une échéance encore à venir dont la date vient de passer : la tâche la met en retard
        long derniere = id(appeler(GET, "/api/contrats/" + contrat + "/echeances"), "$.echeances[11].id");
        long proche = id(appeler(GET, "/api/contrats/" + contrat + "/echeances"), "$.echeances[10].id");
        entityManager.flush();
        jdbc.update("update paiement_loyer set date_echeance = ? where id = ?", AUJOURD_HUI.minusDays(1), derniere);
        jdbc.update("update paiement_loyer set date_echeance = ? where id = ?", AUJOURD_HUI.plusDays(3), proche);
        entityManager.clear();
        org.assertj.core.api.Assertions.assertThat(paiementService.marquerRetards()).isGreaterThanOrEqualTo(1);
        appeler(GET, "/api/paiements/" + derniere)
                .andExpect(jsonPath("$.echeance.statut", is("EN_RETARD")))
                .andExpect(jsonPath("$.contrat.id", is((int) contrat)));

        appeler(GET, "/api/paiements/prochaines?contratId=" + contrat)
                .andExpect(jsonPath("$.content[*].id", hasItem((int) proche)))
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) derniere))));
        appeler(GET, "/api/paiements?statut=EN_ATTENTE&contratId=" + contrat)
                .andExpect(jsonPath("$.content[*].statut", everyItem(is("EN_ATTENTE"))));
    }

    // RG-L7 : seul l'administrateur corrige un paiement, avec un motif, sans dépasser le montant dû
    @Test
    void correctionParLAdministrateur() throws Exception {
        long echeance = premiereEcheance(location());
        long paiement = id(appeler(POST, "/api/paiements/" + echeance + "/encaissements", paiement("400"))
                .andExpect(status().isCreated()), "$.encaissements[0].id");
        String url = "/api/encaissements/" + paiement;
        String correction = """
                {"montant":%s,"datePaiement":"%s","modePaiement":"CHEQUE","motif":"Erreur de saisie"}""";

        en(agent, RoleUtilisateur.AGENT, PUT, url, correction.formatted("900.5", AUJOURD_HUI)).andExpect(status().isForbidden());
        appeler(PUT, url, correction.formatted("900.5", AUJOURD_HUI).replace("Erreur de saisie", ""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.motif").exists());
        appeler(PUT, url, correction.formatted("900.501", AUJOURD_HUI)).andExpect(status().isConflict());
        String numero = JsonPath.read(appeler(GET, url + "/recu").andReturn().getResponse().getContentAsString(),
                "$.paiement.numeroRecu");

        appeler(PUT, url, correction.formatted("900.5", AUJOURD_HUI.minusDays(1))).andExpect(status().isOk())
                .andExpect(jsonPath("$.paiement.numeroRecu", is(numero)))
                .andExpect(jsonPath("$.paiement.motifCorrection", is("Erreur de saisie")))
                .andExpect(jsonPath("$.paiement.modePaiement", is("CHEQUE")))
                .andExpect(jsonPath("$.resteAPayer", vaut(0.0)));
        appeler(GET, "/api/paiements/" + echeance)
                .andExpect(jsonPath("$.echeance.statut", is("PAYE")))
                .andExpect(jsonPath("$.echeance.datePaiement", is(AUJOURD_HUI.minusDays(1).toString())));
        // Correction à la baisse : l'échéance redevient due, et en retard puisque sa date est passée
        appeler(PUT, url, correction.formatted("100", AUJOURD_HUI)).andExpect(status().isOk());
        appeler(GET, "/api/paiements/" + echeance).andExpect(jsonPath("$.echeance.statut", is("EN_RETARD")));
    }

    // Reçus et historique : le client ne voit que ses paiements, sans les notes internes
    @Test
    void recusEtEspaceClient() throws Exception {
        long contrat = location();
        long paiement = id(appeler(POST, "/api/paiements/" + premiereEcheance(contrat) + "/encaissements", paiement("900.5"))
                .andExpect(status().isCreated()), "$.encaissements[0].id");

        appeler(GET, "/api/encaissements/" + paiement + "/recu")
                .andExpect(jsonPath("$.paiement.observation", is("Note interne")))
                .andExpect(jsonPath("$.montantTotal", vaut(900.5)))
                .andExpect(jsonPath("$.resteAPayer", vaut(0.0)))
                .andExpect(jsonPath("$.agent", is("Test Agent")))
                .andExpect(jsonPath("$.paiement.mois", is(YearMonth.from(AUJOURD_HUI).minusMonths(2).getMonthValue())));

        en(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/paiements/" + paiement + "/recu", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paiement.observation", nullValue()));
        en(client, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/paiements", "")
                .andExpect(jsonPath("$.content[*].id", contains((int) paiement)));
        en(autreClient, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/paiements/" + paiement + "/recu", "")
                .andExpect(status().isNotFound());
        en(autreClient, RoleUtilisateur.CLIENT, GET, "/api/mon-espace/paiements", "")
                .andExpect(jsonPath("$.totalElements", is(0)));
        en(client, RoleUtilisateur.CLIENT, GET, "/api/paiements/journal", "").andExpect(status().isForbidden());
        en(client, RoleUtilisateur.CLIENT, POST, "/api/paiements/1/encaissements", paiement("1"))
                .andExpect(status().isForbidden());
        // Historique d'un locataire côté agence
        en(agent, RoleUtilisateur.AGENT, GET, "/api/paiements/journal?clientId=" + client, "")
                .andExpect(jsonPath("$.content[*].id", contains((int) paiement)));
    }

    @Test
    void statistiquesEtExportCsv() throws Exception {
        long contrat = location();
        appeler(POST, "/api/paiements/" + premiereEcheance(contrat) + "/encaissements", paiement("900.5"))
                .andExpect(status().isCreated());
        long vente = vente(true);
        appeler(POST, "/api/contrats/" + vente + "/paiements-vente", paiement("5000")).andExpect(status().isCreated());

        LocalDate debut = YearMonth.from(AUJOURD_HUI).minusMonths(2).atDay(1);
        appeler(GET, "/api/paiements/statistiques?du=" + debut + "&au=" + AUJOURD_HUI)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loyersDus", auMoins(1801.0)))
                .andExpect(jsonPath("$.encaisseLoyers", auMoins(900.5)))
                .andExpect(jsonPath("$.encaisseVentes", auMoins(5000.0)))
                .andExpect(jsonPath("$.tauxRecouvrement", notNullValue()))
                .andExpect(jsonPath("$.nombreImpayes", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.parMois", hasSize(3)))
                .andExpect(jsonPath("$.loyersParProprietaire[*].nomComplet", hasItem("Leila Zzpaiement")))
                // Échéances de la période par statut (les quatre statuts sont toujours présents)
                .andExpect(jsonPath("$.echeancesParStatut", hasSize(4)))
                .andExpect(jsonPath("$.echeancesParStatut[?(@.statut == 'PARTIEL' || @.statut == 'EN_RETARD')].nombre",
                        hasItem(greaterThanOrEqualTo(1))))
                // Recouvrement mois par mois, un point par mois de la période
                .andExpect(jsonPath("$.recouvrementParMois", hasSize(3)))
                .andExpect(jsonPath("$.recouvrementParMois[*].taux", hasItem(notNullValue())));
        appeler(GET, "/api/paiements/statistiques?du=" + AUJOURD_HUI + "&au=" + debut).andExpect(status().isBadRequest());

        String csv = appeler(GET, "/api/paiements/journal/export?bienId=" + bienLocation)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("paiements-")))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(csv.lines().toList())
                .hasSize(2)
                .anySatisfy(ligne -> org.assertj.core.api.Assertions.assertThat(ligne)
                        .contains(";Loyer;").contains(";900,500;").contains("Leila Zzpaiement"));
    }
}
