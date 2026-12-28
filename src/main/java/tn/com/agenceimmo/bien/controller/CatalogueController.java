package tn.com.agenceimmo.bien.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.bien.dto.*;
import tn.com.agenceimmo.bien.service.CatalogueService;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;

import java.util.List;

@Tag(name = "02. Catalogue public")
@RestController
@RequestMapping("/api/catalogue")
@RequiredArgsConstructor
public class CatalogueController {

    private final CatalogueService catalogueService;

    // Tri imposé : un tri libre permettrait de déduire des données masquées (propriétaire, adresse)
    @GetMapping
    public PageResponseDTO<CatalogueBienDTO> rechercher(@ModelAttribute BienFiltreDTO filtre, Pageable pageable) {
        Sort plusRecents = Sort.by(Sort.Direction.DESC, "dateMiseEnLigne", "id");
        return PageResponseDTO.de(catalogueService.rechercher(filtre,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), plusRecents)));
    }

    @GetMapping("/villes")
    public List<String> villes() {
        return catalogueService.villes();
    }

    @GetMapping("/{id}")
    public CatalogueBienDTO consulter(@PathVariable Long id) {
        return catalogueService.consulter(id);
    }
}
