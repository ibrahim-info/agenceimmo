package tn.com.agenceimmo.proprietaire.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.bien.dto.BienResponseDTO;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.proprietaire.dto.*;
import tn.com.agenceimmo.proprietaire.service.ProprietaireService;

@Tag(name = "04. Propriétaires")
@RestController
@RequestMapping("/api/proprietaires")
@RequiredArgsConstructor
public class ProprietaireController {

    private final ProprietaireService proprietaireService;

    // Liste paginée, avec recherche par nom, prénom ou raison sociale
    @GetMapping
    public PageResponseDTO<ProprietaireResponseDTO> rechercher(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Boolean actif,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(proprietaireService.rechercher(q, actif, pageable));
    }

    // Le tri est imposé par la requête : seuls page et size sont pris en compte
    @GetMapping("/classement")
    public PageResponseDTO<ProprietaireClassementDTO> classement(Pageable pageable) {
        return PageResponseDTO.de(proprietaireService.classement(
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize())));
    }

    @GetMapping("/{id}")
    public ProprietaireResponseDTO consulter(@PathVariable Long id) {
        return proprietaireService.consulter(id);
    }

    @GetMapping("/{id}/biens")
    public PageResponseDTO<BienResponseDTO> biens(@PathVariable Long id,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(proprietaireService.biens(id, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProprietaireResponseDTO creer(@Valid @RequestBody ProprietaireRequestDTO dto) {
        return proprietaireService.creer(dto);
    }

    @PutMapping("/{id}")
    public ProprietaireResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody ProprietaireRequestDTO dto) {
        return proprietaireService.modifier(id, dto);
    }

    @PatchMapping("/{id}/activation")
    public ProprietaireResponseDTO activer(@PathVariable Long id) {
        return proprietaireService.changerActivation(id, true);
    }

    @PatchMapping("/{id}/desactivation")
    public ProprietaireResponseDTO desactiver(@PathVariable Long id) {
        return proprietaireService.changerActivation(id, false);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        proprietaireService.supprimer(id);
    }
}
