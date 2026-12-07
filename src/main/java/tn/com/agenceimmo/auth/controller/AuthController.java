package tn.com.agenceimmo.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.auth.dto.ConnexionRequestDTO;
import tn.com.agenceimmo.auth.service.AuthService;
import tn.com.agenceimmo.security.*;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.*;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

import java.time.Duration;
import java.util.Set;

import static tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UtilisateurService utilisateurService;
    private final JwtService jwtService;

    @PostMapping("/client/login")
    public ResponseEntity<UtilisateurResponseDTO> connecterClient(@Valid @RequestBody ConnexionRequestDTO dto,
            HttpServletRequest request) {
        return ouvrirSession(dto, Set.of(CLIENT), request);
    }

    @PostMapping("/pro/login")
    public ResponseEntity<UtilisateurResponseDTO> connecterPro(@Valid @RequestBody ConnexionRequestDTO dto,
            HttpServletRequest request) {
        return ouvrirSession(dto, Set.of(AGENT, ADMIN), request);
    }

    @PostMapping("/client/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurResponseDTO inscrire(@Valid @RequestBody InscriptionRequestDTO dto) {
        return utilisateurService.inscrireClient(dto);
    }

    // 204 pour un visiteur non connecté
    @GetMapping("/moi")
    public ResponseEntity<UtilisateurResponseDTO> moi(@AuthenticationPrincipal UtilisateurConnecte connecte) {
        return connecte == null ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(utilisateurService.consulter(connecte.id()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> deconnecter(@AuthenticationPrincipal UtilisateurConnecte connecte,
            HttpServletRequest request) {
        if (connecte != null) {
            authService.deconnecter(connecte.id());
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO, request)).build();
    }

    private ResponseEntity<UtilisateurResponseDTO> ouvrirSession(ConnexionRequestDTO dto,
            Set<RoleUtilisateur> rolesAutorises, HttpServletRequest request) {
        Utilisateur utilisateur = authService.connecter(dto, rolesAutorises);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(jwtService.generer(utilisateur), JwtService.DUREE, request))
                .body(UtilisateurResponseDTO.de(utilisateur));
    }

    // Cookie illisible en JavaScript, et jamais envoyé depuis un autre site
    private String cookie(String jeton, Duration duree, HttpServletRequest request) {
        return ResponseCookie.from(JwtCookieFilter.COOKIE, jeton).httpOnly(true).secure(request.isSecure())
                .sameSite("Strict").path("/api").maxAge(duree).build().toString();
    }
}
