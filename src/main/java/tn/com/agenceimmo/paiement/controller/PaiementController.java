package tn.com.agenceimmo.paiement.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.paiement.dto.*;
import tn.com.agenceimmo.paiement.service.PaiementService;

@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
public class PaiementController {

    private final PaiementService paiementService;

    @GetMapping
    public PageResponseDTO<PaiementResponseDTO> rechercher(@ModelAttribute PaiementFiltreDTO filtre,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(paiementService.rechercher(filtre, pageable));
    }

    @GetMapping("/{id}")
    public PaiementResponseDTO consulter(@PathVariable Long id) {
        return paiementService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaiementResponseDTO creer(@Valid @RequestBody PaiementRequestDTO dto) {
        return paiementService.creer(dto);
    }

    @PutMapping("/{id}")
    public PaiementResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody PaiementModificationDTO dto) {
        return paiementService.modifier(id, dto);
    }

    @PatchMapping("/{id}/statut")
    public PaiementResponseDTO changerStatut(@PathVariable Long id,
            @Valid @RequestBody StatutPaiementRequestDTO dto) {
        return paiementService.changerStatut(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        paiementService.supprimer(id);
    }
}
