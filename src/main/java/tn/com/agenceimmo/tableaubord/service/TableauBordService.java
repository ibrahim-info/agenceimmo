package tn.com.agenceimmo.tableaubord.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.contrat.entity.StatutContrat;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.tableaubord.dto.TableauBordDTO;
import tn.com.agenceimmo.tableaubord.dto.TableauBordDTO.*;
import tn.com.agenceimmo.utilisateur.repository.ClientRepository;
import tn.com.agenceimmo.visite.entity.StatutVisite;
import tn.com.agenceimmo.visite.repository.VisiteRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TableauBordService {

    private final BienRepository bienRepository;
    private final VisiteRepository visiteRepository;
    private final ContratRepository contratRepository;
    private final ClientRepository clientRepository;

    /** Tableau de bord ; les séries mensuelles couvrent les {@code mois} derniers mois, mois en cours compris. */
    public TableauBordDTO consulter(int mois) {
        YearMonth dernier = YearMonth.now();
        YearMonth premier = dernier.minusMonths(mois - 1L);
        LocalDate du = premier.atDay(1);
        LocalDate finExclue = dernier.plusMonths(1).atDay(1);

        Indicateurs indicateurs = new Indicateurs(
                bienRepository.count(),
                bienRepository.countByStatut(StatutBien.DISPONIBLE),
                visiteRepository.countByStatutAndDateHeureGreaterThanEqual(StatutVisite.PLANIFIEE, LocalDateTime.now()),
                contratRepository.countByStatut(StatutContrat.ACTIF),
                clientRepository.count());

        Map<YearMonth, Long> annonces = new HashMap<>();
        bienRepository.compterMisesEnLigneParMois(du, finExclue)
                .forEach(l -> annonces.merge(YearMonth.of(l.annee(), l.mois()), l.total(), Long::sum));

        Map<YearMonth, Map<String, Long>> visites = new HashMap<>();
        visiteRepository.compterParMoisEtStatut(du.atStartOfDay(), finExclue.atStartOfDay())
                .forEach(l -> visites.computeIfAbsent(YearMonth.of(l.annee(), l.mois()), m -> new LinkedHashMap<>())
                        .put(l.cle().toString(), l.total()));

        List<AnnoncesMois> annoncesParMois = new ArrayList<>();
        List<VisitesMois> visitesParMois = new ArrayList<>();
        for (YearMonth m = premier; !m.isAfter(dernier); m = m.plusMonths(1)) {
            annoncesParMois.add(new AnnoncesMois(m.getYear(), m.getMonthValue(), annonces.getOrDefault(m, 0L)));
            Map<String, Long> parStatut = new LinkedHashMap<>();
            for (StatutVisite statut : StatutVisite.values()) {
                parStatut.put(statut.name(), visites.getOrDefault(m, Map.of()).getOrDefault(statut.name(), 0L));
            }
            visitesParMois.add(new VisitesMois(m.getYear(), m.getMonthValue(), parStatut));
        }

        return new TableauBordDTO(indicateurs, bienRepository.compterParStatut(), bienRepository.compterParVille(),
                bienRepository.compterParOffre(), du, finExclue.minusDays(1), annoncesParMois, visitesParMois);
    }
}
