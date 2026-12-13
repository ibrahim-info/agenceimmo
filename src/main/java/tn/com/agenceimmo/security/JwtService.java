package tn.com.agenceimmo.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class JwtService {

    public static final Duration DUREE = Duration.ofHours(8);
    private static final String VERSION = "version";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public JwtService(@Value("${JWT_SECRET:}") String secret) {
        SecretKey cle = new SecretKeySpec(lireCle(secret), "HmacSHA256");
        encoder = NimbusJwtEncoder.withSecretKey(cle).build();
        decoder = NimbusJwtDecoder.withSecretKey(cle).build();
    }

    public String generer(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(utilisateur.getId().toString())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(DUREE))
                .claim(VERSION, utilisateur.getVersionSession())
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(entete, contenu)).getTokenValue();
    }

    // Cookie de session illisible en JavaScript, et jamais envoyé depuis un autre site. Jeton vide : suppression.
    public String cookie(String jeton, Duration duree, boolean securise) {
        return ResponseCookie.from(JwtCookieFilter.COOKIE, jeton).httpOnly(true).secure(securise)
                .sameSite("Strict").path("/api").maxAge(duree).build().toString();
    }

    /** Contenu du jeton, ou vide s'il est invalide ou expiré. */
    public Optional<Contenu> lire(String jeton) {
        try {
            Jwt jwt = decoder.decode(jeton);
            return Optional.of(new Contenu(Long.valueOf(jwt.getSubject()), jwt.<Number>getClaim(VERSION).intValue()));
        } catch (JwtException e) {
            return Optional.empty();
        }
    }

    public record Contenu(Long utilisateurId, int versionSession) {
    }

    // Sans JWT_SECRET, une clé aléatoire est utilisée : les utilisateurs doivent se reconnecter après un redémarrage
    private byte[] lireCle(String secret) {
        if (secret.isBlank()) {
            byte[] cle = new byte[32];
            new SecureRandom().nextBytes(cle);
            return cle;
        }
        byte[] cle = secret.getBytes(StandardCharsets.UTF_8);
        if (cle.length < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 caractères.");
        }
        return cle;
    }
}
