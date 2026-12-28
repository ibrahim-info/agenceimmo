package tn.com.agenceimmo.actualite.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.actualite.dto.ActualiteRequestDTO;
import tn.com.agenceimmo.actualite.dto.ActualiteResponseDTO;
import tn.com.agenceimmo.actualite.service.ActualiteService;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;

// Actualités et événements, gérés par les agents et les administrateurs (voir SecurityConfig).
@Tag(name = "09. Actualités et événements")
@RestController
@RequestMapping("/api/actualites")
@RequiredArgsConstructor
public class ActualiteController {

    private final ActualiteService actualiteService;

    // Les plus récentes d'abord : seuls page et size sont pris en compte
    @GetMapping
    public PageResponseDTO<ActualiteResponseDTO> lister(Pageable pageable) {
        return PageResponseDTO.de(actualiteService.lister(PageRequest.of(pageable.getPageNumber(),
                pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "id"))));
    }

    @GetMapping("/{id}")
    public ActualiteResponseDTO consulter(@PathVariable Long id) {
        return actualiteService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ActualiteResponseDTO creer(@Valid @RequestBody ActualiteRequestDTO dto) {
        return actualiteService.creer(dto);
    }

    @PutMapping("/{id}")
    public ActualiteResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody ActualiteRequestDTO dto) {
        return actualiteService.modifier(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        actualiteService.supprimer(id);
    }
}
