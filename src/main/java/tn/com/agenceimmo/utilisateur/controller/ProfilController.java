package tn.com.agenceimmo.utilisateur.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.security.JwtService;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

// Profil de l'utilisateur connecté, quel que soit son rôle : l'identifiant vient de la session, jamais de l'URL.
@Tag(name = "12. Mon profil")
@RestController
@RequestMapping("/api/profil")
@RequiredArgsConstructor
public class ProfilController {

    private final UtilisateurService utilisateurService;
    private final JwtService jwtService;

    @GetMapping
    public UtilisateurResponseDTO consulter(@AuthenticationPrincipal UtilisateurConnecte moi) {
        return utilisateurService.consulter(moi.id());
    }

    @PutMapping
    public UtilisateurResponseDTO modifier(@AuthenticationPrincipal UtilisateurConnecte moi,
            @Valid @RequestBody ProfilRequestDTO dto) {
        return utilisateurService.modifierProfil(moi.id(), dto);
    }

    // Les autres sessions sont fermées ; celle-ci reçoit un nouveau cookie et reste ouverte
    @PutMapping("/mot-de-passe")
    public ResponseEntity<UtilisateurResponseDTO> changerMotDePasse(@AuthenticationPrincipal UtilisateurConnecte moi,
            @Valid @RequestBody MotDePasseRequestDTO dto, HttpServletRequest request) {
        Utilisateur utilisateur = utilisateurService.changerMotDePasse(moi.id(), dto);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        jwtService.cookie(jwtService.generer(utilisateur), JwtService.DUREE, request.isSecure()))
                .body(UtilisateurResponseDTO.de(utilisateur));
    }
}
