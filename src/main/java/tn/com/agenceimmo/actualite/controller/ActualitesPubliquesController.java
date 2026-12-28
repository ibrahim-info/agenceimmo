package tn.com.agenceimmo.actualite.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.actualite.dto.ActualiteResponseDTO;
import tn.com.agenceimmo.actualite.service.ActualiteService;

import java.util.List;

// Page d'accueil : actualités publiées, sans connexion (/api/catalogue/** est public en lecture).
@Tag(name = "02. Catalogue public")
@RestController
@RequestMapping("/api/catalogue/actualites")
@RequiredArgsConstructor
public class ActualitesPubliquesController {

    private final ActualiteService actualiteService;

    @GetMapping
    public List<ActualiteResponseDTO> enLigne() {
        return actualiteService.enLigne();
    }
}
