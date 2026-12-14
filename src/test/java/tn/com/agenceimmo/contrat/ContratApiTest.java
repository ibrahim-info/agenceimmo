package tn.com.agenceimmo.contrat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.com.agenceimmo.ApiTest;

import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContratApiTest extends ApiTest {

    private long proprietaireId;
    private long clientId;
    private long agentId;

    @BeforeEach
    void preparer() throws Exception {
        proprietaireId = creerProprietaire("ContratTest", "88881001");
        agentId = creer("/api/utilisateurs", """
                {"nom":"Agent","prenom":"Test","email":"agent.contrat@test.tn",
                 "telephone":"22111111","role":"AGENT","matricule":"AG-C-1","motDePasse":"motdepasse1"}""");
        clientId = creer("/api/auth/client/inscription", """
                {"nom":"Client","prenom":"Test","email":"client.contrat@test.tn",
                 "telephone":"22111112","motDePasse":"motdepasse1"}""");
    }

    private long creerBien(String offreEtPrix) throws Exception {
        return creer("/api/biens", bienJson(proprietaireId, "Tunis", offreEtPrix));
    }

    private long creerContrat(long bienId, String dates) throws Exception {
        return creer("/api/contrats", """
                {"bienId":%d,"clientId":%d,"agentId":%d,"montant":1000.000,%s}"""
                .formatted(bienId, clientId, agentId, dates));
    }

    @Test
    void signatureEtResiliationRestaurentLeStatutPrecedentDuBien() throws Exception {
        long bienId = creerBien("\"typeOffre\":\"VENTE\",\"prixVente\":100000");
        appeler(PATCH, "/api/biens/" + bienId + "/statut", "{\"statut\":\"RESERVE\"}")
                .andExpect(status().isOk());
        long contratId = creerContrat(bienId, "\"dateDebut\":\"2026-12-01\"");

        appeler(PATCH, "/api/contrats/" + contratId + "/statut", "{\"statut\":\"SIGNE\"}")
                .andExpect(jsonPath("$.statut", is("SIGNE")))
                .andExpect(jsonPath("$.dateSignature").isNotEmpty());
        appeler(GET, "/api/biens/" + bienId).andExpect(jsonPath("$.statut", is("VENDU")));
        appeler(PUT, "/api/biens/" + bienId,
                bienJson(proprietaireId, "Tunis", "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900"))
                .andExpect(status().isConflict());

        appeler(PATCH, "/api/contrats/" + contratId + "/statut", "{\"statut\":\"RESILIE\"}")
                .andExpect(jsonPath("$.statut", is("RESILIE")));
        appeler(GET, "/api/biens/" + bienId).andExpect(jsonPath("$.statut", is("RESERVE")));
    }

    @Test
    void finDeLocationEtHistoriqueDuBien() throws Exception {
        long bienId = creerBien("\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900");
        long contratId = creerContrat(bienId,
                "\"dateDebut\":\"%s\",\"dateFin\":\"%s\""
                        .formatted(LocalDate.now().minusMonths(1), LocalDate.now()));

        appeler(PATCH, "/api/contrats/" + contratId + "/statut", "{\"statut\":\"SIGNE\"}")
                .andExpect(jsonPath("$.statut", is("SIGNE")));
        appeler(GET, "/api/biens/" + bienId).andExpect(jsonPath("$.statut", is("LOUE")));
        appeler(PATCH, "/api/contrats/" + contratId + "/statut", "{\"statut\":\"TERMINE\"}")
                .andExpect(jsonPath("$.statut", is("TERMINE")));
        appeler(GET, "/api/biens/" + bienId).andExpect(jsonPath("$.statut", is("DISPONIBLE")));

        appeler(DELETE, "/api/biens/" + bienId).andExpect(status().isNoContent());
        appeler(GET, "/api/biens/" + bienId).andExpect(jsonPath("$.statut", is("RETIRE")));
    }

    @Test
    void datesDeLocationEtFinAnticipeeSontRefusees() throws Exception {
        long bienId = creerBien("\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900");
        appeler(POST, "/api/contrats", """
                {"bienId":%d,"clientId":%d,"agentId":%d,"montant":900,
                 "dateDebut":"2026-12-20","dateFin":"2026-12-10"}"""
                .formatted(bienId, clientId, agentId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dateFin").exists());
        long futur = creerContrat(bienId,
                "\"dateDebut\":\"%s\",\"dateFin\":\"%s\""
                        .formatted(LocalDate.now(), LocalDate.now().plusMonths(1)));
        appeler(PATCH, "/api/contrats/" + futur + "/statut", "{\"statut\":\"SIGNE\"}")
                .andExpect(status().isOk());
        appeler(PATCH, "/api/contrats/" + futur + "/statut", "{\"statut\":\"TERMINE\"}")
                .andExpect(status().isConflict());
    }
}
