package tn.com.agenceimmo.contrat.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.contrat.dto.ContratResponseDTO;
import tn.com.agenceimmo.contrat.service.ContratService;
import tn.com.agenceimmo.paiement.dto.EcheancierDTO;
import tn.com.agenceimmo.paiement.dto.SituationVenteDTO;
import tn.com.agenceimmo.paiement.service.PaiementService;
import tn.com.agenceimmo.security.UtilisateurConnecte;

// Contrats du client connecté, en lecture seule : l'identifiant du client vient de la session.
@Tag(name = "13. Espace client")
@RestController
@RequestMapping("/api/mon-espace/contrats")
@RequiredArgsConstructor
public class MesContratsController {

    private final ContratService contratService;
    private final PaiementService paiementService;

    @GetMapping
    public PageResponseDTO<ContratResponseDTO> lister(@AuthenticationPrincipal UtilisateurConnecte client,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.de(contratService.contratsDuClient(client.id(), pageable));
    }

    @GetMapping("/{id}")
    public ContratResponseDTO consulter(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte client) {
        return contratService.contratDuClient(id, client.id());
    }

    @GetMapping("/{id}/echeances")
    public EcheancierDTO echeancier(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte client) {
        return paiementService.echeancierClient(id, client.id());
    }

    @GetMapping("/{id}/paiements-vente")
    public SituationVenteDTO paiementsVente(@PathVariable Long id, @AuthenticationPrincipal UtilisateurConnecte client) {
        return paiementService.situationVenteClient(id, client.id());
    }
}
