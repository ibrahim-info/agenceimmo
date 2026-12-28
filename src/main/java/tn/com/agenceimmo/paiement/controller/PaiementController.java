package tn.com.agenceimmo.paiement.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.paiement.dto.*;
import tn.com.agenceimmo.paiement.service.PaiementService;
import tn.com.agenceimmo.paiement.service.SuiviPaiementService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

// Routes de la section 10.5 et paiements des ventes. Agents et administrateurs ; correction réservée à l'administrateur.
@Tag(name = "08. Paiements")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PaiementController {

    private final PaiementService paiementService;
    private final SuiviPaiementService suiviPaiementService;

    // ---------------------------------------------------------------- Par contrat

    @GetMapping("/contrats/{id}/echeances")
    public EcheancierDTO echeancier(@PathVariable Long id) {
        return paiementService.echeancier(id);
    }

    @GetMapping("/contrats/{id}/paiements-vente")
    public SituationVenteDTO situationVente(@PathVariable Long id) {
        return paiementService.situationVente(id);
    }

    @PostMapping("/contrats/{id}/paiements-vente")
    @ResponseStatus(HttpStatus.CREATED)
    public SituationVenteDTO encaisserVente(@PathVariable Long id, @Valid @RequestBody EncaissementRequestDTO dto) {
        return paiementService.encaisserVente(id, dto);
    }

    // ---------------------------------------------------------------- Échéances de loyer

    // Liste filtrable : contratId, clientId, bienId, statut, mois, annee, du, au
    @GetMapping("/paiements")
    public PageResponseDTO<EcheanceListeDTO> echeances(@ModelAttribute EcheanceFiltreDTO filtre,
            @PageableDefault(sort = {"dateEcheance", "id"}) Pageable pageable) {
        return PageResponseDTO.de(suiviPaiementService.echeances(filtre, pageable));
    }

    @GetMapping("/paiements/impayes")
    public PageResponseDTO<EcheanceListeDTO> impayes(@ModelAttribute EcheanceFiltreDTO filtre, Pageable pageable) {
        return PageResponseDTO.de(suiviPaiementService.impayes(filtre, pageable));
    }

    @GetMapping("/paiements/prochaines")
    public PageResponseDTO<EcheanceListeDTO> prochaines(@ModelAttribute EcheanceFiltreDTO filtre, Pageable pageable) {
        return PageResponseDTO.de(suiviPaiementService.prochaines(filtre, pageable));
    }

    @GetMapping("/paiements/statistiques")
    public StatistiquesPaiementsDTO statistiques(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        // Par défaut : depuis le 1er janvier de l'année en cours
        LocalDate fin = au != null ? au : LocalDate.now();
        return suiviPaiementService.statistiques(du != null ? du : fin.withDayOfYear(1), fin);
    }

    // Journal des paiements reçus (loyers et ventes) : type, contratId, clientId, bienId, numeroRecu, du, au
    @GetMapping("/paiements/journal")
    public PageResponseDTO<PaiementDTO> journal(@ModelAttribute JournalFiltreDTO filtre, Pageable pageable) {
        return PageResponseDTO.de(suiviPaiementService.journal(filtre, pageable));
    }

    @GetMapping("/paiements/journal/export")
    public ResponseEntity<byte[]> exporter(@ModelAttribute JournalFiltreDTO filtre) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"paiements-" + LocalDate.now() + ".csv\"")
                .body(suiviPaiementService.exporterCsv(filtre).getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/paiements/{id}")
    public EcheanceDetailDTO echeance(@PathVariable Long id) {
        return paiementService.echeance(id);
    }

    @PostMapping("/paiements/{id}/encaissements")
    @ResponseStatus(HttpStatus.CREATED)
    public EcheanceResponseDTO encaisser(@PathVariable Long id, @Valid @RequestBody EncaissementRequestDTO dto) {
        return paiementService.encaisser(id, dto);
    }

    // ---------------------------------------------------------------- Paiements reçus

    @GetMapping("/encaissements/{id}/recu")
    public RecuDTO recu(@PathVariable Long id) {
        return paiementService.recu(id);
    }

    // RG-L7 (ADMIN uniquement, voir SecurityConfig)
    @PutMapping("/encaissements/{id}")
    public RecuDTO corriger(@PathVariable Long id, @Valid @RequestBody CorrectionRequestDTO dto) {
        return paiementService.corriger(id, dto);
    }
}
