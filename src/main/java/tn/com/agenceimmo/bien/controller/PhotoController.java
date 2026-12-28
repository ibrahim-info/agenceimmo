package tn.com.agenceimmo.bien.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.bien.service.StockagePhotoService;

import java.time.Duration;

// Photos des biens envoyées depuis un ordinateur. Publiques, comme le catalogue (voir SecurityConfig).
@Tag(name = "02. Catalogue public")
@RestController
@RequestMapping("/api/photos")
@RequiredArgsConstructor
public class PhotoController {

    private final StockagePhotoService stockagePhotoService;

    // Un nom de fichier n'est jamais réutilisé : la photo peut rester longtemps en cache
    @GetMapping("/{nom}")
    public ResponseEntity<Resource> lire(@PathVariable String nom) {
        return ResponseEntity.ok()
                .contentType(stockagePhotoService.type(nom))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(stockagePhotoService.lire(nom));
    }
}
