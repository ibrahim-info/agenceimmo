package tn.com.agenceimmo.utilisateur.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.utilisateur.dto.UtilisateurResponseDTO;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

// Liste des clients (utilisateurs au rôle CLIENT), consultable par les agents et l'administrateur.
// q : recherche facultative par nom, prénom ou email (choix du client d'un contrat).
// /api/utilisateurs reste réservé à l'administrateur (voir SecurityConfig).
@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public PageResponseDTO<UtilisateurResponseDTO> lister(@RequestParam(required = false) String q,
            Pageable pageable) {
        return PageResponseDTO.de(utilisateurService.rechercher(RoleUtilisateur.CLIENT, q,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("nom", "id"))));
    }
}
