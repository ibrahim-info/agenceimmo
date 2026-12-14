package tn.com.agenceimmo.paiement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.com.agenceimmo.ApiTest;

import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaiementApiTest extends ApiTest {

    private long contratId;
    private long proprietaireId;
    private long clientId;
    private long agentId;

    @BeforeEach
    void preparer() throws Exception {
        proprietaireId = creerProprietaire("PaiementTest", "88882001");
        agentId = creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"agent.paiement@test.tn",
                 "telephone":"22121111","role":"AGENT","matricule":"AG-P-1","motDePasse":"motdepasse1"}""");
        clientId = creer("/api/auth/client/inscription", """
                {"nom":"Client","prenom":"Test","email":"client.paiement@test.tn",
                 "telephone":"22121112","motDePasse":"motdepasse1"}""");
        long bienId = creer("/api/biens", bienJson(proprietaireId, "Tunis",
                "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900"));
        contratId = creer("/api/contrats", """
                {"bienId":%d,"clientId":%d,"agentId":%d,"montant":900,
                 "dateDebut":"%s","dateFin":"%s"}"""
                .formatted(bienId, clientId, agentId, LocalDate.now(), LocalDate.now().plusMonths(1)));
        appeler(PATCH, "/api/contrats/" + contratId + "/statut", "{\"statut\":\"SIGNE\"}")
                .andExpect(status().isOk());
    }

    @Test
    void paiementManuelPeutEtreModifiePuisRegle() throws Exception {
        long paiementId = creer("/api/paiements", """
                {"contratId":%d,"montant":450.500,"dateEcheance":"%s"}"""
                .formatted(contratId, LocalDate.now().plusDays(5)));
        appeler(GET, "/api/paiements?contratId=" + contratId)
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].statut", is("EN_ATTENTE")));

        appeler(PUT, "/api/paiements/" + paiementId, """
                {"montant":500,"dateEcheance":"%s"}""".formatted(LocalDate.now().plusDays(10)))
                .andExpect(jsonPath("$.montant", is(500)));
        appeler(PATCH, "/api/paiements/" + paiementId + "/statut", "{\"statut\":\"PAYE\"}")
                .andExpect(status().isConflict());
        appeler(PATCH, "/api/paiements/" + paiementId + "/statut",
                "{\"statut\":\"PAYE\",\"modePaiement\":\"VIREMENT\"}")
                .andExpect(jsonPath("$.statut", is("PAYE")))
                .andExpect(jsonPath("$.modePaiement", is("VIREMENT")))
                .andExpect(jsonPath("$.datePaiement").isNotEmpty());
        appeler(DELETE, "/api/paiements/" + paiementId).andExpect(status().isConflict());
    }

    @Test
    void paiementNePeutPasEtreCreeSurUnBrouillon() throws Exception {
        long autreBienId = creer("/api/biens", bienJson(proprietaireId, "Sousse",
                "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":700"));
        long brouillon = creer("/api/contrats", """
                {"bienId":%d,"clientId":%d,"agentId":%d,"montant":900,
                 "dateDebut":"%s","dateFin":"%s"}"""
                .formatted(autreBienId, clientId, agentId, LocalDate.now(), LocalDate.now().plusMonths(1)));
        appeler(POST, "/api/paiements", """
                {"contratId":%d,"montant":200,"dateEcheance":"%s"}"""
                .formatted(brouillon, LocalDate.now().plusDays(1)))
                .andExpect(status().isConflict());
    }
}
