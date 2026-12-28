package tn.com.agenceimmo.visite.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.visite.dto.DemandeVisiteRequestDTO;
import tn.com.agenceimmo.visite.dto.MotifRequestDTO;
import tn.com.agenceimmo.visite.dto.VisiteResponseDTO;
import tn.com.agenceimmo.visite.service.VisiteService;

// Demandes de visite du client connecté : l'identifiant du client vient toujours de la session.
@Tag(name = "13. Espace client")
@RestController
@RequestMapping("/api/mon-espace/visites")
@RequiredArgsConstructor
public class MesVisitesController {

    private final VisiteService visiteService;

    @GetMapping
    public PageResponseDTO<VisiteResponseDTO> lister(@AuthenticationPrincipal UtilisateurConnecte client,
            @PageableDefault(sort = {"dateHeure", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(visiteService.visitesDuClient(client.id(), pageable));
    }

    @GetMapping("/{id}")
    public VisiteResponseDTO consulter(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte client) {
        return visiteService.visiteDuClient(id, client.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VisiteResponseDTO demander(@Valid @RequestBody DemandeVisiteRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte client) {
        return visiteService.demander(dto, client.id());
    }

    @PutMapping("/{id}")
    public VisiteResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody DemandeVisiteRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte client) {
        return visiteService.modifierDemande(id, dto, client.id());
    }

    @PatchMapping("/{id}/annulation")
    public VisiteResponseDTO annuler(@PathVariable Long id, @Valid @RequestBody MotifRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte client) {
        return visiteService.annulerParClient(id, dto.motif(), client.id());
    }
}
