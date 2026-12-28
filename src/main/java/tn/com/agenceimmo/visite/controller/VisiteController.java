package tn.com.agenceimmo.visite.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.visite.dto.*;
import tn.com.agenceimmo.visite.service.VisiteService;

import java.time.LocalDateTime;
import java.util.List;

// Routes de la section 10.3, plus la confirmation et le refus des demandes des clients.
// Accès réservé au back-office (agents et administrateurs, voir SecurityConfig).
@Tag(name = "06. Visites")
@RestController
@RequestMapping("/api/visites")
@RequiredArgsConstructor
public class VisiteController {

    private final VisiteService visiteService;

    // Liste filtrable : agentId, bienId, clientId, statut, debut, fin
    @GetMapping
    public PageResponseDTO<VisiteResponseDTO> rechercher(@ModelAttribute VisiteFiltreDTO filtre,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur,
            @PageableDefault(sort = {"dateHeure", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(visiteService.rechercher(filtre, utilisateur, pageable));
    }

    @GetMapping("/planning")
    public List<VisiteResponseDTO> planningAgent(@RequestParam Long agentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.planningAgent(agentId, debut, fin, utilisateur);
    }

    @GetMapping("/bien/{bienId}")
    public List<VisiteResponseDTO> planningBien(@PathVariable Long bienId) {
        return visiteService.planningBien(bienId);
    }

    @GetMapping("/agenda")
    public AgendaDTO agenda(@AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.agenda(utilisateur);
    }

    @GetMapping("/statistiques")
    public List<VisitesParBienEtMoisDTO> statistiques(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.statistiquesParBienEtMois(debut, fin, utilisateur);
    }

    @GetMapping("/{id}")
    public VisiteResponseDTO consulter(@PathVariable Long id,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.consulter(id, utilisateur);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VisiteResponseDTO planifier(@Valid @RequestBody VisiteRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.planifier(dto, utilisateur);
    }

    @PutMapping("/{id}")
    public VisiteResponseDTO reprogrammer(@PathVariable Long id, @Valid @RequestBody VisiteRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.reprogrammer(id, dto, utilisateur);
    }

    @PatchMapping("/{id}/confirmation")
    public VisiteResponseDTO confirmer(@PathVariable Long id, @Valid @RequestBody ConfirmationRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.confirmer(id, dto, utilisateur);
    }

    @PatchMapping("/{id}/refus")
    public VisiteResponseDTO refuser(@PathVariable Long id, @Valid @RequestBody MotifRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.refuser(id, dto.motif(), utilisateur);
    }

    @PatchMapping("/{id}/cloture")
    public VisiteResponseDTO cloturer(@PathVariable Long id, @Valid @RequestBody ClotureRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.cloturer(id, dto, utilisateur);
    }

    @PatchMapping("/{id}/annulation")
    public VisiteResponseDTO annuler(@PathVariable Long id, @Valid @RequestBody MotifRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.annuler(id, dto.motif(), utilisateur);
    }

    @PatchMapping("/{id}/commentaire")
    public VisiteResponseDTO modifierCommentaire(@PathVariable Long id, @Valid @RequestBody CommentaireRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        return visiteService.modifierCommentaire(id, dto.commentaire(), utilisateur);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        visiteService.supprimer(id, utilisateur);
    }
}
