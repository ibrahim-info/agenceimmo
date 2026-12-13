package tn.com.agenceimmo.paiement.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * RG-L3 : chaque nuit, les échéances dépassées et non soldées passent à EN_RETARD (section 4.3).
 * Elle tourne aussi au démarrage, pour rattraper les nuits où l'application était arrêtée.
 * L'heure se règle avec app.paiements.cron-retards (par défaut 00:05 chaque jour).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TacheRetardsLoyers {

    private final PaiementService paiementService;

    @Scheduled(cron = "${app.paiements.cron-retards:0 5 0 * * *}")
    @EventListener(ApplicationReadyEvent.class)
    public void marquerRetards() {
        int nombre = paiementService.marquerRetards();
        if (nombre > 0) {
            log.info("{} échéance(s) de loyer passée(s) en retard", nombre);
        }
    }
}
