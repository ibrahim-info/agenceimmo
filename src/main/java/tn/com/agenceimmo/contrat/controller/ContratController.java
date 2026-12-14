package tn.com.agenceimmo.contrat.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.contrat.dto.*;
import tn.com.agenceimmo.contrat.service.ContratService;

@RestController
@RequestMapping("/api/contrats")
@RequiredArgsConstructor
public class ContratController {

    private final ContratService contratService;

    @GetMapping
    public PageResponseDTO<ContratResponseDTO> rechercher(@ModelAttribute ContratFiltreDTO filtre,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(contratService.rechercher(filtre, pageable));
    }

    @GetMapping("/references")
    public ContratReferencesDTO references() {
        return contratService.references();
    }

    @GetMapping("/{id}")
    public ContratResponseDTO consulter(@PathVariable Long id) {
        return contratService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContratResponseDTO creer(@Valid @RequestBody ContratRequestDTO dto) {
        return contratService.creer(dto);
    }

    @PutMapping("/{id}")
    public ContratResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody ContratRequestDTO dto) {
        return contratService.modifier(id, dto);
    }

    @PatchMapping("/{id}/statut")
    public ContratResponseDTO changerStatut(@PathVariable Long id,
            @Valid @RequestBody StatutContratRequestDTO dto) {
        return contratService.changerStatut(id, dto.statut());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        contratService.supprimer(id);
    }
}
