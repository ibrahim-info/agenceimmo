package tn.com.agenceimmo.controller;
import tn.com.agenceimmo.utilisateur.entity.Bien;
import tn.com.agenceimmo.utilisateur.entity.BienService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import java.util.List;

@RestController
@RequestMapping("/api/biens")
@CrossOrigin(origins = "http://localhost:5173")
@RequiredArgsConstructor
public class BienController {
    private final BienService bienService;

    @GetMapping
    public List<Bien> listerBiens() {
        return bienService.getAllBiens();
    }

    @PostMapping("/proprietaire/{proprietaireId}")
    public ResponseEntity<Bien> ajouterBien(@RequestBody Bien bien, @PathVariable Long proprietaireId) {
        return ResponseEntity.ok(bienService.creerBien(bien, proprietaireId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerBien(@PathVariable Long id) {
        bienService.supprimerBien(id);
        return ResponseEntity.noContent().build();
    }
}

