package tn.com.agenceimmo;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base des tests d'API. Chaque test est annulé à la fin (rollback) : aucune donnée ne reste en base.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTest {

    @Autowired
    protected MockMvc mvc;

    // Requête envoyée par un administrateur connecté
    protected ResultActions appeler(HttpMethod methode, String url, String json) throws Exception {
        return mvc.perform(request(methode, url).with(user("admin").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions appeler(HttpMethod methode, String url) throws Exception {
        return appeler(methode, url, "");
    }

    protected long creer(String url, String json) throws Exception {
        String reponse = appeler(HttpMethod.POST, url, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
    }

    protected long creerProprietaire(String nom, String cin) throws Exception {
        return creer("/api/proprietaires", """
                {"typePersonne":"PHYSIQUE","nom":"%s","prenom":"Leila","cin":"%s","email":"%s@test.tn",
                 "telephone":"22 123 456"}""".formatted(nom, cin, cin));
    }

    protected String bienJson(long proprietaireId, String ville, String offreEtPrix) {
        return """
                {"typeBien":"VILLA","titre":"Villa avec jardin","ville":"%s","superficie":200,"nombrePieces":5,
                 "proprietaireId":%d,%s}""".formatted(ville, proprietaireId, offreEtPrix);
    }

    // Un montant BigDecimal s'écrit 400 ou 400.000 selon son échelle : seule la valeur compte
    protected static org.hamcrest.Matcher<Object> vaut(double attendu) {
        return new org.hamcrest.CustomMatcher<>("montant " + attendu) {
            @Override
            public boolean matches(Object valeur) {
                return valeur instanceof Number n && n.doubleValue() == attendu;
            }
        };
    }

    // CIN de test (8 chiffres) propre à chaque email
    protected static String cin(String email) {
        return "%08d".formatted(Math.floorMod(email.hashCode(), 100_000_000));
    }
}
