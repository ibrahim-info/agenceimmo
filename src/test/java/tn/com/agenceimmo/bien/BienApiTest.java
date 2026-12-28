package tn.com.agenceimmo.bien;

import org.junit.jupiter.api.*;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import tn.com.agenceimmo.ApiTest;
import tn.com.agenceimmo.bien.entity.*;
import tn.com.agenceimmo.bien.repository.BienRepository;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BienApiTest extends ApiTest {

    private static final String VENTE = "\"typeOffre\":\"VENTE\",\"prixVente\":350000";
    private static final String LOCATION = "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":900.500";
    private static final String VILLE = "VilleDeTest";

    @Autowired
    private BienRepository bienRepository;

    private long proprietaire;

    @BeforeEach
    void preparer() throws Exception {
        proprietaire = creerProprietaire("Zztest", "99999901");
    }

    private long creerBien(String offre) throws Exception {
        return creer("/api/biens", bienJson(proprietaire, VILLE, offre));
    }

    private void passerA(long id, String statut, int codeAttendu) throws Exception {
        appeler(PATCH, "/api/biens/" + id + "/statut", "{\"statut\":\"" + statut + "\"}")
                .andExpect(status().is(codeAttendu));
    }

    @Test
    void creationAvecReferenceEtValeursParDefaut() throws Exception {
        appeler(GET, "/api/biens/" + creerBien(VENTE))
                .andExpect(jsonPath("$.reference", matchesPattern("BIEN-\\d{4}-\\d{4}")))
                .andExpect(jsonPath("$.statut", is("DISPONIBLE")))
                .andExpect(jsonPath("$.dateMiseEnLigne", notNullValue()))
                .andExpect(jsonPath("$.proprietaire.nomComplet", is("Leila Zztest")));
    }

    @Test
    void prixSelonTypeOffre() throws Exception {
        appeler(POST, "/api/biens", bienJson(proprietaire, VILLE, "\"typeOffre\":\"VENTE\",\"loyerMensuel\":900"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.prixVente").exists());
        appeler(POST, "/api/biens", bienJson(proprietaire, VILLE, "\"typeOffre\":\"LOCATION\",\"loyerMensuel\":0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.loyerMensuel").exists());
    }

    @Test
    void champsInvalides() throws Exception {
        appeler(POST, "/api/biens", "{\"titre\":\"abc\",\"codePostal\":\"12\",\"superficie\":0,\"etage\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.keys()", containsInAnyOrder("typeBien", "typeOffre", "titre",
                        "ville", "codePostal", "superficie", "etage", "proprietaireId")));
        appeler(POST, "/api/biens", "{\"typeBien\":\"CHATEAU\"}").andExpect(status().isBadRequest());
        appeler(GET, "/api/biens?statut=INCONNU").andExpect(status().isBadRequest());
        appeler(GET, "/api/biens?sort=inconnu").andExpect(status().isBadRequest());
        appeler(GET, "/api/biens/abc").andExpect(status().isBadRequest());
    }

    @Test
    void proprietaireExistantEtActif() throws Exception {
        appeler(POST, "/api/biens", bienJson(999999999, VILLE, VENTE)).andExpect(status().isNotFound());
        appeler(PATCH, "/api/proprietaires/" + proprietaire + "/desactivation").andExpect(status().isOk());
        appeler(POST, "/api/biens", bienJson(proprietaire, VILLE, VENTE)).andExpect(status().isConflict());
    }

    @Test
    void transitionsDeStatut() throws Exception {
        long id = creerBien(VENTE);
        passerA(id, "VENDU", 409);
        passerA(id, "LOUE", 409);
        passerA(id, "DISPONIBLE", 409);
        passerA(id, "RESERVE", 200);
        passerA(id, "RETIRE", 409);
        passerA(id, "DISPONIBLE", 200);
        passerA(id, "RETIRE", 200);
        passerA(id, "RESERVE", 409);
        passerA(id, "DISPONIBLE", 200);
        bienRepository.findById(id).orElseThrow().setStatut(StatutBien.VENDU);
        passerA(id, "DISPONIBLE", 409);
        appeler(DELETE, "/api/biens/" + id).andExpect(status().isConflict());
    }

    @Test
    void rechercheMulticriteres() throws Exception {
        creerBien(VENTE);
        creerBien(LOCATION);
        String url = "/api/biens?ville=villedetest";
        appeler(GET, url).andExpect(jsonPath("$.totalElements", is(2)));
        appeler(GET, url + "&offre=VENTE&type=VILLA&statut=DISPONIBLE&surfaceMin=200&pieces=5&prixMin=350000")
                .andExpect(jsonPath("$.totalElements", is(1)));
        appeler(GET, url + "&prixMax=1000").andExpect(jsonPath("$.content[*].typeOffre", contains("LOCATION")));
        appeler(GET, url + "&pieces=4").andExpect(jsonPath("$.totalElements", is(0)));
        appeler(GET, url + "&size=1").andExpect(jsonPath("$.totalPages", is(2)));
        assertEquals(2, bienRepository.findByVilleAndTypeBienAndStatut(VILLE, TypeBien.VILLA, StatutBien.DISPONIBLE)
                .size());
        appeler(GET, "/api/biens/repartition")
                .andExpect(jsonPath("$.parVille[?(@.ville == 'VilleDeTest')].total", contains(2)))
                .andExpect(jsonPath("$.parStatut[?(@.statut == 'DISPONIBLE')]", hasSize(1)));
    }

    @Test
    void equipementsEtMisesEnAvantDansLeCatalogue() throws Exception {
        long villa = creer("/api/biens", bienJson(proprietaire, VILLE, VENTE
                + ",\"nombreSallesBain\":3,\"equipements\":[\"PISCINE\",\"JARDIN\"],\"prestige\":true"));
        creer("/api/biens", bienJson(proprietaire, VILLE, LOCATION + ",\"opportunite\":true")
                .replace("VILLA", "BUREAU"));
        appeler(GET, "/api/biens/" + villa)
                .andExpect(jsonPath("$.nombreSallesBain", is(3)))
                .andExpect(jsonPath("$.equipements", contains("JARDIN", "PISCINE")))
                .andExpect(jsonPath("$.prestige", is(true)))
                .andExpect(jsonPath("$.opportunite", is(false)));

        String catalogue = "/api/catalogue?ville=" + VILLE;
        appeler(GET, catalogue + "&prestige=true").andExpect(jsonPath("$.content[*].id", contains((int) villa)))
                .andExpect(jsonPath("$.content[0].equipements", hasSize(2)));
        appeler(GET, catalogue + "&opportunite=true").andExpect(jsonPath("$.content[*].typeBien", contains("BUREAU")));
        appeler(GET, catalogue + "&professionnel=true").andExpect(jsonPath("$.totalElements", is(1)));
        String reference = JsonPath.read(appeler(GET, "/api/biens/" + villa).andReturn().getResponse()
                .getContentAsString(), "$.reference");
        appeler(GET, catalogue + "&reference=" + reference.toLowerCase())
                .andExpect(jsonPath("$.content[*].id", contains((int) villa)));

        // Modifier un bien remplace ses équipements
        appeler(PUT, "/api/biens/" + villa, bienJson(proprietaire, VILLE, VENTE + ",\"equipements\":[\"PARKING\"]"))
                .andExpect(jsonPath("$.equipements", contains("PARKING")))
                .andExpect(jsonPath("$.prestige", is(false)));
    }

    @Test
    void photosLimiteesADix() throws Exception {
        String url = "/api/biens/" + creerBien(VENTE) + "/photos";
        for (int i = 0; i < 10; i++) {
            appeler(POST, url, "{\"url\":\"https://exemple.tn/" + i + ".jpg\"}").andExpect(status().isCreated());
        }
        appeler(POST, url, "{\"url\":\"https://exemple.tn/10.jpg\"}").andExpect(status().isConflict());
        appeler(POST, url, "{\"url\":\"javascript:alert(1)\"}").andExpect(status().isBadRequest());
        appeler(DELETE, url + "?url=https://exemple.tn/0.jpg").andExpect(jsonPath("$.photos", hasSize(9)));
        appeler(DELETE, url + "?url=https://exemple.tn/0.jpg").andExpect(status().isNotFound());
    }

    @Test
    void modificationEtSuppression() throws Exception {
        long id = creerBien(VENTE);
        appeler(PUT, "/api/biens/" + id, bienJson(proprietaire, VILLE, LOCATION))
                .andExpect(jsonPath("$.loyerMensuel", is(900.5))).andExpect(jsonPath("$.prixVente", nullValue()));
        appeler(DELETE, "/api/biens/" + id).andExpect(status().isNoContent());
        appeler(GET, "/api/biens/" + id).andExpect(status().isNotFound());
    }

    private ResultActions envoyerPhoto(long bien, byte[] contenu) throws Exception {
        MockMultipartFile fichier = new MockMultipartFile("fichier", "photo.png", "image/png", contenu);
        return mvc.perform(multipart("/api/biens/" + bien + "/photos/fichier").file(fichier)
                .with(user("agent").roles("AGENT")).with(csrf()));
    }

    // Photo choisie sur l'ordinateur : enregistrée par le serveur et servie publiquement
    @Test
    void photoEnvoyeeDepuisLOrdinateur() throws Exception {
        long id = creerBien(VENTE);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        String reponse = envoyerPhoto(id, png).andExpect(status().isCreated())
                .andExpect(jsonPath("$.photos[0]", matchesPattern("/api/photos/[0-9a-f-]{36}\\.png")))
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(reponse, "$.photos[0]");
        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));

        // Le contenu décide du type, pas le nom ni le type annoncé
        envoyerPhoto(id, "<script>alert(1)</script>".getBytes())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.fichier").exists());
        mvc.perform(get("/api/photos/..%2F..%2Fpom.xml")).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/photos/inconnue.png")).andExpect(status().isNotFound());

        appeler(DELETE, "/api/biens/" + id + "/photos?url=" + url).andExpect(jsonPath("$.photos", hasSize(0)));
    }

    // Le lien collé est remplacé par la position ; l'adresse exacte reste absente du catalogue
    @Test
    void emplacementSurLaCarte() throws Exception {
        String offre = "\"typeOffre\":\"VENTE\",\"prixVente\":1000,\"adresse\":\"12 rue Zz\",\"emplacement\":\"%s\"";
        long id = creer("/api/biens", bienJson(proprietaire, "Tunis",
                offre.formatted("https://www.google.com/maps/@36.8,10.2,15z")));
        appeler(GET, "/api/biens/" + id).andExpect(jsonPath("$.emplacement", is("36.8,10.2")));
        appeler(GET, "/api/catalogue/" + id).andExpect(jsonPath("$.emplacement", is("36.8,10.2")))
                .andExpect(jsonPath("$.adresse").doesNotExist());
        appeler(PUT, "/api/biens/" + id, bienJson(proprietaire, "Tunis", offre.formatted("Lac 2")))
                .andExpect(jsonPath("$.emplacement", is("Lac 2")));
        appeler(PUT, "/api/biens/" + id, bienJson(proprietaire, "Tunis", offre.formatted("https://exemple.tn")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.emplacement").exists());
    }
}
