package tn.com.agenceimmo.contrat.controller;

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
import tn.com.agenceimmo.contrat.dto.*;
import tn.com.agenceimmo.contrat.service.ContratService;
import tn.com.agenceimmo.security.UtilisateurConnecte;

// Contrats de vente et de location, gérés par les agents et les administrateurs (voir SecurityConfig).
@Tag(name = "07. Contrats")
@RestController
@RequestMapping("/api/contrats")
@RequiredArgsConstructor
public class ContratController {

    private final ContratService contratService;

    // Liste paginée et recherche multicritères
    @GetMapping
    public PageResponseDTO<ContratResponseDTO> rechercher(@ModelAttribute ContratFiltreDTO filtre,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(contratService.rechercher(filtre, pageable));
    }

    @GetMapping("/{id}")
    public ContratResponseDTO consulter(@PathVariable Long id) {
        return contratService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContratResponseDTO creer(@Valid @RequestBody ContratRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte auteur) {
        return contratService.creer(dto, auteur);
    }

    @PutMapping("/{id}")
    public ContratResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody ContratRequestDTO dto,
            @AuthenticationPrincipal UtilisateurConnecte auteur) {
        return contratService.modifier(id, dto, auteur);
    }

    // Signature : le contrat passe de BROUILLON à ACTIF
    @PatchMapping("/{id}/activation")
    public ContratResponseDTO activer(@PathVariable Long id, @Valid @RequestBody ActivationRequestDTO dto) {
        return contratService.activer(id, dto.dateSignature());
    }

    @PatchMapping("/{id}/terminaison")
    public ContratResponseDTO terminer(@PathVariable Long id, @Valid @RequestBody TerminaisonRequestDTO dto) {
        return contratService.terminer(id, dto.dateTransfert());
    }

    @PatchMapping("/{id}/resiliation")
    public ContratResponseDTO resilier(@PathVariable Long id, @Valid @RequestBody ResiliationRequestDTO dto) {
        return contratService.resilier(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        contratService.supprimer(id);
    }
}
