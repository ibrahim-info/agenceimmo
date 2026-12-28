package tn.com.agenceimmo.utilisateur.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

// Gestion des comptes, réservée à l'administrateur (voir SecurityConfig).
@Tag(name = "11. Utilisateurs")
@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public PageResponseDTO<UtilisateurResponseDTO> rechercher(@RequestParam(required = false) RoleUtilisateur role,
            Pageable pageable) {
        return PageResponseDTO.de(utilisateurService.rechercher(role,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("nom", "id"))));
    }

    @GetMapping("/{id}")
    public UtilisateurResponseDTO consulter(@PathVariable Long id) {
        return utilisateurService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurResponseDTO creer(@Valid @RequestBody CompteRequestDTO dto) {
        return utilisateurService.creerComptePro(dto);
    }

    @PutMapping("/{id}")
    public UtilisateurResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody CompteRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte admin) {
        return utilisateurService.modifierCompte(id, dto, admin.id());
    }

    // Remet le mot de passe à UtilisateurService.MOT_DE_PASSE_REINITIALISE et ferme les sessions du compte
    @PatchMapping("/{id}/reinitialisation-mot-de-passe")
    public UtilisateurResponseDTO reinitialiserMotDePasse(@PathVariable Long id,
            @AuthenticationPrincipal UtilisateurConnecte admin) {
        return utilisateurService.reinitialiserMotDePasse(id, admin.id());
    }

    @PatchMapping("/{id}/activation")
    public UtilisateurResponseDTO activer(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte admin) {
        return utilisateurService.changerActivation(id, true, admin.id());
    }

    @PatchMapping("/{id}/desactivation")
    public UtilisateurResponseDTO desactiver(@PathVariable Long id,
            @AuthenticationPrincipal UtilisateurConnecte admin) {
        return utilisateurService.changerActivation(id, false, admin.id());
    }
}
