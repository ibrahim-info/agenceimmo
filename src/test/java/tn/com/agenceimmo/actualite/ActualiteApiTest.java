package tn.com.agenceimmo.actualite;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tn.com.agenceimmo.ApiTest;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ActualiteApiTest extends ApiTest {

    private static final String URL = "/api/actualites";
    private static final LocalDate AUJOURD_HUI = LocalDate.now();

    private String evenement(String titre, LocalDate debut, LocalDate fin, boolean publiee) {
        return """
                {"type":"EVENEMENT","titre":"%s","texte":"Texte","dateDebut":"%s","dateFin":%s,"lieu":"Tunis",
                 "publiee":%b}""".formatted(titre, debut, fin == null ? "null" : "\"" + fin + "\"", publiee);
    }

    private ResultActions enTantQue(String role, HttpMethod methode, String url, String json) throws Exception {
        return mvc.perform(request(methode, url).with(user("test").roles(role)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // Page d'accueil, vue par un visiteur
    private ResultActions accueil() throws Exception {
        return mvc.perform(get("/api/catalogue/actualites")).andExpect(status().isOk());
    }

    // Dates passées lointaines ou du jour : les événements de test passent avant ceux de la base
    @Test
    void seulLePublieEtNonPasseEstEnLigne() throws Exception {
        creer(URL, evenement("Zz en cours", AUJOURD_HUI.minusYears(50), AUJOURD_HUI, true));
        creer(URL, evenement("Zz brouillon", AUJOURD_HUI.minusYears(50), AUJOURD_HUI, false));
        creer(URL, evenement("Zz passe", AUJOURD_HUI.minusDays(1), null, true));
        accueil().andExpect(jsonPath("$[0].titre", is("Zz en cours")))
                .andExpect(jsonPath("$[*].titre", not(hasItem("Zz brouillon"))))
                .andExpect(jsonPath("$[*].titre", not(hasItem("Zz passe"))))
                .andExpect(jsonPath("$.length()", lessThanOrEqualTo(5)));
    }

    @Test
    void modificationPuisSuppression() throws Exception {
        long id = creer(URL, evenement("Zz test", AUJOURD_HUI.minusYears(50), AUJOURD_HUI, true));
        accueil().andExpect(jsonPath("$[*].titre", hasItem("Zz test")));
        appeler(PUT, URL + "/" + id, evenement("Zz test", AUJOURD_HUI.minusYears(50), AUJOURD_HUI, false))
                .andExpect(status().isOk());
        accueil().andExpect(jsonPath("$[*].titre", not(hasItem("Zz test"))));
        // Devenue une simple actualité, elle perd sa date et son lieu
        appeler(PUT, URL + "/" + id, evenement("Zz test", AUJOURD_HUI, null, true).replace("EVENEMENT", "ACTUALITE"))
                .andExpect(jsonPath("$.dateDebut", nullValue())).andExpect(jsonPath("$.lieu", nullValue()));
        appeler(DELETE, URL + "/" + id).andExpect(status().isNoContent());
        appeler(GET, URL + "/" + id).andExpect(status().isNotFound());
    }

    @Test
    void donneesInvalides() throws Exception {
        appeler(POST, URL, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.type").exists())
                .andExpect(jsonPath("$.fieldErrors.titre").exists()).andExpect(jsonPath("$.fieldErrors.texte").exists())
                .andExpect(jsonPath("$.fieldErrors.publiee").exists());
        appeler(POST, URL, "{\"type\":\"EVENEMENT\",\"titre\":\"T\",\"texte\":\"T\",\"publiee\":true}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dateDebut").exists()).andExpect(jsonPath("$.fieldErrors.lieu").exists());
        appeler(POST, URL, evenement("T", AUJOURD_HUI, AUJOURD_HUI.minusDays(1), true))
                .andExpect(jsonPath("$.fieldErrors.dateFin").exists());
    }

    @Test
    void droitsParRole() throws Exception {
        String json = evenement("Zz droits", AUJOURD_HUI, null, true);
        enTantQue("AGENT", POST, URL, json).andExpect(status().isCreated());
        enTantQue("DIRECTEUR", GET, URL, "").andExpect(status().isOk());
        enTantQue("DIRECTEUR", POST, URL, json).andExpect(status().isForbidden());
        enTantQue("CLIENT", GET, URL, "").andExpect(status().isForbidden());
        enTantQue("CLIENT", POST, URL, json).andExpect(status().isForbidden());
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }
}
