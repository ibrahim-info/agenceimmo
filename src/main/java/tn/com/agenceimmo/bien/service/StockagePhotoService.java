package tn.com.agenceimmo.bien.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;
import tn.com.agenceimmo.commun.exception.RessourceIntrouvableException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Photos des biens envoyées depuis l'ordinateur de l'agent : enregistrées dans un dossier du serveur
 * (app.photos.dossier) et servies par PhotoController à l'adresse /api/photos/{nom}.
 * Le nom du fichier est généré : le nom d'origine n'est jamais utilisé.
 */
@Service
public class StockagePhotoService {

    public static final String PREFIXE_URL = "/api/photos/";
    private static final Pattern NOM_VALIDE = Pattern.compile("[0-9a-f-]{36}\\.(jpg|png|gif|webp)");

    private final Path dossier;

    public StockagePhotoService(@Value("${app.photos.dossier:uploads/photos}") String dossier) {
        this.dossier = Path.of(dossier).toAbsolutePath().normalize();
    }

    /**
     * Enregistre l'image et renvoie son URL. Le type est déterminé par le contenu du fichier,
     * pas par son nom ni par le type annoncé par le navigateur.
     * Si la transaction en cours est annulée, le fichier est supprimé.
     */
    public String enregistrer(MultipartFile fichier) {
        String extension = extension(fichier);
        String nom = UUID.randomUUID() + "." + extension;
        Path cible = dossier.resolve(nom);
        try (InputStream contenu = fichier.getInputStream()) {
            Files.createDirectories(dossier);
            Files.copy(contenu, cible);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer la photo", e);
        }
        apresTransaction(TransactionSynchronization.STATUS_ROLLED_BACK, cible);
        return PREFIXE_URL + nom;
    }

    public Resource lire(String nom) {
        Path fichier = chemin(nom);
        if (fichier == null || !Files.isRegularFile(fichier)) {
            throw new RessourceIntrouvableException("Photo introuvable : " + nom);
        }
        return new PathResource(fichier);
    }

    public MediaType type(String nom) {
        return switch (nom.substring(nom.lastIndexOf('.') + 1)) {
            case "png" -> MediaType.IMAGE_PNG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> MediaType.IMAGE_JPEG;
        };
    }

    /** Supprime le fichier d'une photo envoyée, une fois la transaction validée. Une URL externe est ignorée. */
    public void supprimer(String url) {
        if (url.startsWith(PREFIXE_URL)) {
            Path fichier = chemin(url.substring(PREFIXE_URL.length()));
            if (fichier != null) {
                apresTransaction(TransactionSynchronization.STATUS_COMMITTED, fichier);
            }
        }
    }

    // Seuls les noms générés sont acceptés : empêche de lire un fichier hors du dossier
    private Path chemin(String nom) {
        return NOM_VALIDE.matcher(nom).matches() ? dossier.resolve(nom) : null;
    }

    // Supprime le fichier quand la transaction se termine avec le statut donné
    private void apresTransaction(int statut, Path fichier) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int resultat) {
                if (resultat == statut) {
                    try {
                        Files.deleteIfExists(fichier);
                    } catch (IOException ignoree) {
                        // Fichier orphelin sans conséquence pour les données
                    }
                }
            }
        });
    }

    // Reconnaît JPEG, PNG, GIF et WebP à leurs premiers octets
    private static String extension(MultipartFile fichier) {
        byte[] debut;
        try (InputStream contenu = fichier.getInputStream()) {
            debut = contenu.readNBytes(12);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire la photo", e);
        }
        if (commencePar(debut, 0, 0xFF, 0xD8, 0xFF)) {
            return "jpg";
        }
        if (commencePar(debut, 0, 0x89, 'P', 'N', 'G')) {
            return "png";
        }
        if (commencePar(debut, 0, 'G', 'I', 'F', '8')) {
            return "gif";
        }
        if (commencePar(debut, 0, 'R', 'I', 'F', 'F') && commencePar(debut, 8, 'W', 'E', 'B', 'P')) {
            return "webp";
        }
        throw new DonneesInvalidesException(Map.of("fichier", "Le fichier doit être une image JPEG, PNG, GIF ou WebP"));
    }

    private static boolean commencePar(byte[] octets, int position, int... attendus) {
        if (octets.length < position + attendus.length) {
            return false;
        }
        return Arrays.equals(Arrays.copyOfRange(octets, position, position + attendus.length),
                toBytes(attendus));
    }

    private static byte[] toBytes(int[] valeurs) {
        byte[] octets = new byte[valeurs.length];
        for (int i = 0; i < valeurs.length; i++) {
            octets[i] = (byte) valeurs[i];
        }
        return octets;
    }
}
