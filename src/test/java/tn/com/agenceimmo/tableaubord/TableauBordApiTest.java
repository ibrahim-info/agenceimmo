package tn.com.agenceimmo.tableaubord;

import org.junit.jupiter.api.Test;
import tn.com.agenceimmo.ApiTest;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TableauBordApiTest extends ApiTest {

    @Test
    void indicateursRepartitionsEtSeriesMensuelles() throws Exception {
        long proprietaire = creerProprietaire("Zztableau", "99999907");
        creer("/api/biens", bienJson(proprietaire, "VilleTableau", "\"typeOffre\":\"VENTE\",\"prixVente\":200000"));
        creer("/api/biens", bienJson(proprietaire, "VilleTableau", "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":800"));

        appeler(GET, "/api/tableau-de-bord?mois=3")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indicateurs.biens", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.indicateurs.biensDisponibles", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.indicateurs.clients").isNumber())
                .andExpect(jsonPath("$.parVille[?(@.ville == 'VilleTableau')].total", contains(2)))
                .andExpect(jsonPath("$.parOffre[*].offre", hasItems("VENTE", "LOCATION")))
                // Trois mois, le dernier étant le mois en cours, où les deux biens ont été mis en ligne
                .andExpect(jsonPath("$.annoncesParMois", hasSize(3)))
                .andExpect(jsonPath("$.annoncesParMois[2].total", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.visitesParMois", hasSize(3)))
                .andExpect(jsonPath("$.visitesParMois[0].parStatut.PLANIFIEE").isNumber());
    }

    @Test
    void periodeInvalide() throws Exception {
        appeler(GET, "/api/tableau-de-bord?mois=0").andExpect(status().isBadRequest());
    }
}
