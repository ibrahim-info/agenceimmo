package tn.com.agenceimmo.utilisateur.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.commun.dto.PageResponseDTO;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.service.UtilisateurService;

// Clients (utilisateurs au rôle CLIENT) : gérés par les agents et l'administrateur, consultés par le directeur.
// Seul l'administrateur supprime. Les visites et contrats d'un client se lisent avec /api/visites?clientId=
// et /api/contrats?clientId=.
// /api/utilisateurs reste réservé à l'administrateur (voir SecurityConfig).
@Tag(name = "05. Clients")
@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

    private final UtilisateurService utilisateurService;

    // q : recherche facultative par nom, prénom, email ou CIN
    @GetMapping
    public PageResponseDTO<UtilisateurResponseDTO> lister(@RequestParam(required = false) String q,
            Pageable pageable) {
        return PageResponseDTO.de(utilisateurService.rechercher(RoleUtilisateur.CLIENT, q,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("nom", "id"))));
    }

    @GetMapping("/{id}")
    public UtilisateurResponseDTO consulter(@PathVariable Long id) {
        return utilisateurService.consulterClient(id);
    }

    // Client enregistré par l'agence : mêmes règles que l'inscription, le mot de passe initial lui est communiqué
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurResponseDTO creer(@Valid @RequestBody InscriptionRequestDTO dto) {
        return utilisateurService.inscrireClient(dto);
    }

    @PutMapping("/{id}")
    public UtilisateurResponseDTO modifier(@PathVariable Long id, @Valid @RequestBody ProfilRequestDTO dto) {
        return utilisateurService.modifierClient(id, dto);
    }

    // Suppression, ou désactivation si le client a des visites ou des contrats (RG-C3)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        utilisateurService.supprimerClient(id);
    }
}
