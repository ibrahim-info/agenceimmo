package tn.com.agenceimmo.bien.service;

import org.springframework.stereotype.Service;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Emplacement d'un bien sur la carte. L'agent écrit un quartier ou colle un lien Google Maps ;
// on n'enregistre que le nom du lieu ou ses coordonnées « latitude,longitude », jamais le lien.
@Service
public class EmplacementCarteService {

    private static final int LONGUEUR_MAX = 255;
    private static final String NOMBRE = "(-?\\d{1,3}(?:\\.\\d+)?)";

    private static final Pattern LIEN = Pattern.compile("https?://[^\\s\"'<>]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOTE_GOOGLE = Pattern.compile("(www\\.|maps\\.)?google\\.(com|[a-z]{2}|com?\\.[a-z]{2})");
    private static final Pattern COORDONNEES = Pattern.compile("\\s*" + NOMBRE + "\\s*,\\s*" + NOMBRE + "\\s*");
    // Repère du lieu, puis lien d'intégration (longitude en premier), puis centre de la carte
    private static final Pattern REPERE = Pattern.compile("!3d" + NOMBRE + "!4d" + NOMBRE);
    private static final Pattern INTEGRATION = Pattern.compile("!2d" + NOMBRE + "!3d" + NOMBRE);
    private static final Pattern CENTRE = Pattern.compile("/@" + NOMBRE + "," + NOMBRE);
    private static final Pattern PARAMETRE = Pattern.compile("[?&](?:q|query|ll)=([^&#]+)");
    private static final Pattern LIEU = Pattern.compile("/maps/(?:place|search)/([^/?#@]+)");

    // Sans suivre les redirections : on lit seulement l'adresse vers laquelle un lien court renvoie
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(4)).build();

    /** Nom du lieu ou coordonnées à enregistrer ; null si le champ est vide. */
    public String normaliser(String saisie) {
        if (saisie == null || saisie.isBlank()) {
            return null;
        }
        Matcher lien = LIEN.matcher(saisie);
        String emplacement = lien.find() ? depuisLien(lien.group()) : saisie.trim();
        Matcher coordonnees = COORDONNEES.matcher(emplacement);
        if (coordonnees.matches()) {
            return coordonnees(coordonnees.group(1), coordonnees.group(2));
        }
        if (emplacement.length() > LONGUEUR_MAX) {
            throw refus(LONGUEUR_MAX + " caractères maximum");
        }
        return emplacement;
    }

    private String depuisLien(String lien) {
        URI uri = uri(lien);
        if (estLienCourt(uri)) {
            uri = uri(destination(uri));
        }
        if (uri.getHost() == null || !HOTE_GOOGLE.matcher(uri.getHost().toLowerCase()).matches()) {
            throw refus("Ce lien n'est pas un lien Google Maps. Vous pouvez aussi écrire le nom du quartier.");
        }
        return extraire(uri.toString());
    }

    private String extraire(String lien) {
        String url = lien.replace("%21", "!").replace("%2C", ",").replace("%2c", ",");
        Matcher m = REPERE.matcher(url);
        if (m.find()) {
            return m.group(1) + "," + m.group(2);
        }
        m = INTEGRATION.matcher(url);
        if (m.find()) {
            return m.group(2) + "," + m.group(1);
        }
        m = PARAMETRE.matcher(url);
        if (m.find()) {
            return decoder(m.group(1));
        }
        m = CENTRE.matcher(url);
        if (m.find()) {
            return m.group(1) + "," + m.group(2);
        }
        m = LIEU.matcher(url);
        if (m.find()) {
            return decoder(m.group(1));
        }
        throw refus("Aucun lieu trouvé dans ce lien. Ouvrez le lieu dans Google Maps, puis copiez son lien.");
    }

    // Seuls les liens courts de Google Maps sont appelés : le serveur ne visite jamais une autre adresse
    private boolean estLienCourt(URI uri) {
        String hote = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        return hote.equals("maps.app.goo.gl")
                || hote.equals("goo.gl") && uri.getPath() != null && uri.getPath().startsWith("/maps/");
    }

    private String destination(URI court) {
        DonneesInvalidesException echec = refus("Ce lien court n'a pas pu être ouvert. "
                + "Vérifiez-le, ou écrivez le nom du quartier.");
        try {
            URI adresse = URI.create("https://" + court.getHost() + court.getRawPath());
            HttpRequest requete = HttpRequest.newBuilder(adresse).timeout(Duration.ofSeconds(6)).GET().build();
            return client.send(requete, HttpResponse.BodyHandlers.discarding())
                    .headers().firstValue("location").orElseThrow(() -> echec);
        } catch (IOException e) {
            throw echec;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw echec;
        }
    }

    private String coordonnees(String latitude, String longitude) {
        if (Math.abs(Double.parseDouble(latitude)) > 90 || Math.abs(Double.parseDouble(longitude)) > 180) {
            throw refus("Coordonnées invalides : latitude puis longitude, par exemple 36.8380,10.2410");
        }
        return latitude + "," + longitude;
    }

    private URI uri(String lien) {
        try {
            return URI.create(lien);
        } catch (IllegalArgumentException e) {
            throw refus("Ce lien est invalide.");
        }
    }

    private String decoder(String valeur) {
        try {
            return URLDecoder.decode(valeur, StandardCharsets.UTF_8).trim();
        } catch (IllegalArgumentException e) {
            throw refus("Ce lien est invalide.");
        }
    }

    private DonneesInvalidesException refus(String message) {
        return new DonneesInvalidesException(Map.of("emplacement", message));
    }
}
