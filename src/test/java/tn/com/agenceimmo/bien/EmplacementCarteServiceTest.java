package tn.com.agenceimmo.bien;

import org.junit.jupiter.api.Test;
import tn.com.agenceimmo.bien.service.EmplacementCarteService;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;

import static org.junit.jupiter.api.Assertions.*;

// Test unitaire, sans base ni réseau (les liens courts, qui demandent Internet, ne sont pas testés ici)
class EmplacementCarteServiceTest {

    private final EmplacementCarteService service = new EmplacementCarteService();

    @Test
    void quartierOuCoordonnees() {
        assertNull(service.normaliser(null));
        assertNull(service.normaliser("  "));
        assertEquals("Les Berges du Lac 2", service.normaliser(" Les Berges du Lac 2 "));
        assertEquals("36.8380,10.2410", service.normaliser("36.8380, 10.2410"));
    }

    @Test
    void lienGoogleMaps() {
        String maps = "https://www.google.com/maps";
        assertEquals("36.84,10.25", service.normaliser(
                maps + "/place/Lac+2/@36.8,10.2,15z/data=!3m1!4b1!8m2!3d36.84!4d10.25?entry=ttu"));
        assertEquals("36.8,10.2", service.normaliser(maps + "/@36.8,10.2,15z"));
        assertEquals("36.8,10.2", service.normaliser(maps + "/search/?api=1&query=36.8%2C10.2"));
        assertEquals("La Marsa, Tunis", service.normaliser("https://maps.google.com/?q=La+Marsa,+Tunis"));
        assertEquals("Cité Ennasr", service.normaliser("https://www.google.tn/maps/place/Cit%C3%A9+Ennasr/"));
        // Code « Intégrer une carte », et texte partagé depuis un téléphone
        assertEquals("36.84,10.25", service.normaliser(
                "<iframe src=\"" + maps + "/embed?pb=!1m18!1d3193!2d10.25!3d36.84!2m3\" width=\"600\"></iframe>"));
        assertEquals("36.8,10.2", service.normaliser("Lac 2\n" + maps + "/@36.8,10.2,15z"));
    }

    @Test
    void saisieRefusee() {
        for (String saisie : new String[] {"https://exemple.tn/maps/@36.8,10.2", "https://google.com.exemple.tn/maps/@1,2",
                "http://localhost:8081/api", "https://goo.gl/autre", "https://www.google.com/maps", "95.0,10.2",
                "https://www.google.com/maps/place/%ZZ", "a".repeat(256)}) {
            assertThrows(DonneesInvalidesException.class, () -> service.normaliser(saisie), saisie);
        }
    }
}
