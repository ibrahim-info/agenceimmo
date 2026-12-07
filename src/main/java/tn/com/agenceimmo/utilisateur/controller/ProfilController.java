package tn.com.agenceimmo.utilisateur.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

// Profil du client connecté : l'identifiant vient de la session, jamais de l'URL.
@RestController
@RequestMapping("/api/mon-espace/profil")
@RequiredArgsConstructor
public class ProfilController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public UtilisateurResponseDTO consulter(@AuthenticationPrincipal UtilisateurConnecte client) {
        return utilisateurService.consulter(client.id());
    }

    @PutMapping
    public UtilisateurResponseDTO modifier(@AuthenticationPrincipal UtilisateurConnecte client,
            @Valid @RequestBody ProfilRequestDTO dto) {
        return utilisateurService.modifierProfil(client.id(), dto);
    }
}
