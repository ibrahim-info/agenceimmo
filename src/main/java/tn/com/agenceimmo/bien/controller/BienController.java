package tn.com.agenceimmo.bien.controller;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.service.BienService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import tn.com.agenceimmo.bien.dto.*;
import tn.com.agenceimmo.bien.service.BienService;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;

@RestController
@RequestMapping("/api/biens")
@CrossOrigin(origins = "http://localhost:5173")
@RequiredArgsConstructor
public class BienController {

    private final BienService bienService;

    // Liste paginée et recherche multicritères
    @GetMapping
    public List<Bien> listerBiens() {
        return bienService.getAllBiens();
    public PageResponseDTO<BienResponseDTO> rechercher(@ModelAttribute BienFiltreDTO filtre,
            @PageableDefault(sort = {"dateMiseEnLigne", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(bienService.rechercher(filtre, pageable));
    }

    @GetMapping("/repartition")
    public RepartitionDTO repartition() {
        return bienService.repartition();
    }

    @GetMapping("/{id}")
    public BienResponseDTO consulter(@PathVariable Long id) {
        return bienService.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BienResponseDTO creer(@Valid @RequestBody BienRequestDTO dto) {
        return bienService.creer(dto);
    }

    @PutMapping("/{id}")
    public BienResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody BienRequestDTO dto) {
        return bienService.modifier(id, dto);
    }

    @PatchMapping("/{id}/statut")
    public BienResponseDTO changerStatut(@PathVariable Long id, @Valid @RequestBody StatutRequestDTO dto) {
        return bienService.changerStatut(id, dto.statut());
    }

    @PostMapping("/proprietaire/{proprietaireId}")
    public ResponseEntity<Bien> ajouterBien(@RequestBody Bien bien, @PathVariable Long proprietaireId) {
        return ResponseEntity.ok(bienService.creerBien(bien, proprietaireId));
    @PostMapping("/{id}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public BienResponseDTO ajouterPhoto(@PathVariable Long id, @Valid @RequestBody PhotoRequestDTO dto) {
        return bienService.ajouterPhoto(id, dto.url());
    }

    @DeleteMapping("/{id}/photos")
    public BienResponseDTO retirerPhoto(@PathVariable Long id, @RequestParam String url) {
        return bienService.retirerPhoto(id, url);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerBien(@PathVariable Long id) {
        bienService.supprimerBien(id);
        return ResponseEntity.noContent().build();
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        bienService.supprimer(id);
    }
}
