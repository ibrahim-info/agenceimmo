package tn.com.agenceimmo.tableaubord.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.com.agenceimmo.tableaubord.dto.TableauBordDTO;
import tn.com.agenceimmo.tableaubord.service.TableauBordService;

@Tag(name = "10. Tableau de bord")
@RestController
@RequestMapping("/api/tableau-de-bord")
@RequiredArgsConstructor
public class TableauBordController {

    private final TableauBordService tableauBordService;

    // Lecture seule : ouvert à l'agent, à l'administrateur et au directeur (règle GET /api/** de SecurityConfig)
    @GetMapping
    public TableauBordDTO consulter(@RequestParam(defaultValue = "12") @Min(1) @Max(36) int mois) {
        return tableauBordService.consulter(mois);
    }
}
