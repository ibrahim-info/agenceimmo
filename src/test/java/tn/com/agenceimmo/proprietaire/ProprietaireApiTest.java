package tn.com.agenceimmo.proprietaire;

import org.junit.jupiter.api.Test;
import tn.com.agenceimmo.ApiTest;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProprietaireApiTest extends ApiTest {

    private static final String URL = "/api/proprietaires";

    @Test
    void champsObligatoiresSelonLeTypeDePersonne() throws Exception {
        appeler(POST, URL, "{\"typePersonne\":\"PHYSIQUE\",\"telephone\":\"22123456\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("nom", "prenom")));
        appeler(POST, URL, "{\"typePersonne\":\"MORALE\",\"telephone\":\"22123456\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.raisonSociale").exists());
        appeler(POST, URL, "{\"typePersonne\":\"MORALE\",\"telephone\":\"123\",\"email\":\"x\",\"cin\":\"1\"}")
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("telephone", "email", "cin")));
    }

    @Test
    void emailCinEtMatriculeUniques() throws Exception {
        long id = creerProprietaire("Zztest", "99999901");
        String debut = "{\"typePersonne\":\"PHYSIQUE\",\"nom\":\"A\",\"prenom\":\"B\",\"telephone\":\"+216 22 123 456\",";
        appeler(POST, URL, debut + "\"cin\":\"99999901\"}").andExpect(status().isConflict());
        appeler(POST, URL, debut + "\"email\":\"99999901@test.tn\"}").andExpect(status().isConflict());
        appeler(PUT, URL + "/" + id, debut + "\"cin\":\"99999901\"}").andExpect(status().isOk());

        String societe = "{\"typePersonne\":\"MORALE\",\"raisonSociale\":\"Zz SARL\",\"telephone\":\"71123456\","
                + "\"matriculeFiscal\":\"ZZ-TEST-1\"}";
        creer(URL, societe);
        appeler(POST, URL, societe).andExpect(status().isConflict());
    }

    @Test
    void rechercheTextuelleInsensibleALaCasse() throws Exception {
        long id = creerProprietaire("Zztest", "99999901");
        creer(URL, "{\"typePersonne\":\"MORALE\",\"raisonSociale\":\"Immo ZZTEST\",\"telephone\":\"71123456\"}");
        appeler(GET, URL + "?q=zZtEs").andExpect(jsonPath("$.totalElements", is(2)));
        appeler(PATCH, URL + "/" + id + "/desactivation").andExpect(jsonPath("$.actif", is(false)));
        appeler(GET, URL + "?q=zztest&actif=true").andExpect(jsonPath("$.totalElements", is(1)));
        appeler(PATCH, URL + "/" + id + "/activation").andExpect(jsonPath("$.actif", is(true)));
    }

    @Test
    void suppressionOuDesactivation() throws Exception {
        long avecBien = creerProprietaire("Zztest", "99999901");
        long sansBien = creerProprietaire("Zztest", "99999902");
        creer("/api/biens", bienJson(avecBien, "Tunis", "\"typeOffre\":\"VENTE\",\"prixVente\":1000"));

        appeler(GET, URL + "/" + avecBien + "/biens").andExpect(jsonPath("$.content[0].statut", is("DISPONIBLE")));
        appeler(GET, URL + "/classement?size=2000")
                .andExpect(jsonPath("$.content[?(@.id == " + avecBien + ")].nombreBiens", contains(1)))
                .andExpect(jsonPath("$.content[?(@.id == " + sansBien + ")].nombreBiens", contains(0)));

        appeler(DELETE, URL + "/" + avecBien).andExpect(status().isNoContent());
        appeler(GET, URL + "/" + avecBien).andExpect(jsonPath("$.actif", is(false)));
        appeler(DELETE, URL + "/" + sansBien).andExpect(status().isNoContent());
        appeler(GET, URL + "/" + sansBien).andExpect(status().isNotFound());
    }

    @Test
    void triInconnuRefuse() throws Exception {
        for (String tri : new String[] {"xxx", "Nom", "nom.xxx", "nom&sort=xxx"}) {
            appeler(GET, URL + "?sort=" + tri).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.sort").exists());
        }
        for (String tri : new String[] {"id", "typePersonne", "nom", "prenom", "raisonSociale", "email", "telephone",
                "actif", "dateInscription"}) {
            appeler(GET, URL + "?sort=" + tri + ",desc").andExpect(status().isOk());
            appeler(GET, URL + "?sort=" + tri + ",asc,ignorecase").andExpect(status().isOk());
        }
    }
}
