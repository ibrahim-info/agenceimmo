package tn.com.agenceimmo.paiement.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.paiement.dto.JournalFiltreDTO;
import tn.com.agenceimmo.paiement.dto.PaiementDTO;
import tn.com.agenceimmo.paiement.dto.RecuDTO;
import tn.com.agenceimmo.paiement.service.PaiementService;
import tn.com.agenceimmo.paiement.service.SuiviPaiementService;
import tn.com.agenceimmo.security.UtilisateurConnecte;

// Paiements du client connecté, en lecture seule : l'identifiant du client vient de la session.
@Tag(name = "13. Espace client")
@RestController
@RequestMapping("/api/mon-espace/paiements")
@RequiredArgsConstructor
public class MesPaiementsController {

    private final PaiementService paiementService;
    private final SuiviPaiementService suiviPaiementService;

    @GetMapping
    public PageResponseDTO<PaiementDTO> lister(@ModelAttribute JournalFiltreDTO filtre,
            @AuthenticationPrincipal UtilisateurConnecte client, Pageable pageable) {
        return PageResponseDTO.de(suiviPaiementService.journalClient(filtre, client.id(), pageable));
    }

    @GetMapping("/{id}/recu")
    public RecuDTO recu(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte client) {
        return paiementService.recuClient(id, client.id());
    }
}
