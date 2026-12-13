package tn.com.agenceimmo.paiement.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;
import tn.com.agenceimmo.paiement.dto.*;
import tn.com.agenceimmo.paiement.entity.Encaissement;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import tn.com.agenceimmo.paiement.repository.EncaissementRepository;
import tn.com.agenceimmo.paiement.repository.PaiementLoyerRepository;
import tn.com.agenceimmo.paiement.repository.PaiementSpecifications;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/**
 * Suivi des paiements (section 8.6, requêtes avancées) : listes d'échéances, impayés, prochaines échéances,
 * journal des paiements reçus, export CSV et indicateurs. Lecture seule : les règlements passent par PaiementService.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SuiviPaiementService {

    // « Prochaines échéances » : dues dans les 7 prochains jours
    public static final int JOURS_PROCHAINES = 7;
    private static final int LIGNES_EXPORT_MAX = 10_000;
    private static final Sort JOURNAL = Sort.by(Sort.Direction.DESC, "datePaiement", "id");

    private final PaiementLoyerRepository paiementLoyerRepository;
    private final EncaissementRepository encaissementRepository;

    public Page<EcheanceListeDTO> echeances(EcheanceFiltreDTO filtre, Pageable pageable) {
        return paiementLoyerRepository.findAll(PaiementSpecifications.echeances(filtre), pageable)
                .map(EcheanceListeDTO::de);
    }

    // Impayés et retards : échéances EN_RETARD ou PARTIEL, les plus anciennes d'abord
    public Page<EcheanceListeDTO> impayes(EcheanceFiltreDTO filtre, Pageable pageable) {
        return echeances(filtre.impayesSeulement(), parAnciennete(pageable));
    }

    // Échéances non soldées dues aujourd'hui ou dans les 7 prochains jours
    public Page<EcheanceListeDTO> prochaines(EcheanceFiltreDTO filtre, Pageable pageable) {
        LocalDate aujourdhui = LocalDate.now();
        return echeances(filtre.nonSoldeesEntre(aujourdhui, aujourdhui.plusDays(JOURS_PROCHAINES)),
                parAnciennete(pageable));
    }

    // Journal des paiements reçus (loyers et ventes), du plus récent au plus ancien
    public Page<PaiementDTO> journal(JournalFiltreDTO filtre, Pageable pageable) {
        return encaissementRepository.findAll(PaiementSpecifications.journal(filtre),
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), JOURNAL)).map(PaiementDTO::de);
    }

    // Espace client : historique de ses paiements, tous contrats confondus
    public Page<PaiementDTO> journalClient(JournalFiltreDTO filtre, Long clientId, Pageable pageable) {
        return encaissementRepository.findAll(PaiementSpecifications.journal(filtre.duClient(clientId)),
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), JOURNAL)).map(PaiementDTO::pourClient);
    }

    /**
     * Export CSV du journal : séparateur « ; » et virgule décimale, comme l'attend un tableur réglé en français ;
     * le BOM UTF-8 fait reconnaître les accents.
     */
    public String exporterCsv(JournalFiltreDTO filtre) {
        List<Encaissement> paiements = encaissementRepository.findAll(PaiementSpecifications.journal(filtre), JOURNAL);
        if (paiements.size() > LIGNES_EXPORT_MAX) {
            throw new DonneesInvalidesException(Map.of("du",
                    "Plus de " + LIGNES_EXPORT_MAX + " paiements : réduisez la période"));
        }
        StringBuilder csv = new StringBuilder("﻿");
        csv.append("Reçu;Date;Type;Contrat;Bien;Client;Propriétaire;Période;Montant (TND);Mode;Observation;Correction\r\n");
        for (Encaissement e : paiements) {
            PaiementDTO p = PaiementDTO.de(e);
            ContexteContratDTO c = p.contrat();
            ligne(csv, p.numeroRecu(), p.datePaiement().toString(), e.isLoyer() ? "Loyer" : "Vente", c.numero(),
                    c.bien().reference() + " " + c.bien().titre(), c.client().nomComplet(), c.proprietaire().nomComplet(),
                    e.isLoyer() ? String.format("%02d/%d", p.mois(), p.annee()) : "",
                    p.montant().setScale(3, RoundingMode.HALF_UP).toPlainString().replace('.', ','),
                    p.modePaiement().name(), p.observation(), p.motifCorrection());
        }
        return csv.toString();
    }

    public StatistiquesPaiementsDTO statistiques(LocalDate du, LocalDate au) {
        if (du.isAfter(au)) {
            throw new DonneesInvalidesException(Map.of("au", "La fin doit être postérieure au début"));
        }
        Object[] periode = paiementLoyerRepository.totauxSurPeriode(du, au).getFirst();
        BigDecimal dus = (BigDecimal) periode[0];
        BigDecimal payes = (BigDecimal) periode[1];
        BigDecimal taux = taux(dus, payes);
        Object[] impayes = paiementLoyerRepository.impayes().getFirst();

        // Montants reçus mois par mois, y compris les mois sans paiement
        Map<YearMonth, BigDecimal[]> mois = new TreeMap<>();
        for (YearMonth m = YearMonth.from(du); !m.isAfter(YearMonth.from(au)); m = m.plusMonths(1)) {
            mois.put(m, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        ajouter(mois, encaissementRepository.totauxParMois(true, du, au), 0);
        ajouter(mois, encaissementRepository.totauxParMois(false, du, au), 1);
        BigDecimal loyers = mois.values().stream().map(t -> t[0]).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ventes = mois.values().stream().map(t -> t[1]).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<StatistiquesPaiementsDTO.Proprietaire> proprietaires = encaissementRepository
                .loyersParProprietaire(du, au, PageRequest.of(0, 10)).stream()
                .map(l -> {
                    Proprietaire p = (Proprietaire) l[0];
                    return new StatistiquesPaiementsDTO.Proprietaire(p.getId(), p.getNomComplet(), (BigDecimal) l[1]);
                }).toList();

        return new StatistiquesPaiementsDTO(du, au, dus, payes, taux, loyers, ventes,
                ((Number) impayes[0]).longValue(), (BigDecimal) impayes[1],
                mois.entrySet().stream().map(e -> new StatistiquesPaiementsDTO.Mois(e.getKey().getYear(),
                        e.getKey().getMonthValue(), e.getValue()[0], e.getValue()[1])).toList(),
                proprietaires, echeancesParStatut(du, au), recouvrementParMois(du, au));
    }

    // Part réglée des loyers dus, en pourcentage (null sans loyer dû)
    private static BigDecimal taux(BigDecimal dus, BigDecimal payes) {
        return dus.signum() == 0 ? null
                : payes.multiply(BigDecimal.valueOf(100)).divide(dus, 1, RoundingMode.HALF_UP);
    }

    // Tous les statuts, même absents de la période (nombre 0)
    private List<StatistiquesPaiementsDTO.EcheancesStatut> echeancesParStatut(LocalDate du, LocalDate au) {
        Map<StatutPaiement, Object[]> lignes = new EnumMap<>(StatutPaiement.class);
        paiementLoyerRepository.parStatutSurPeriode(du, au).forEach(l -> lignes.put((StatutPaiement) l[0], l));
        return Arrays.stream(StatutPaiement.values()).map(statut -> {
            Object[] l = lignes.get(statut);
            return l == null
                    ? new StatistiquesPaiementsDTO.EcheancesStatut(statut, 0, BigDecimal.ZERO, BigDecimal.ZERO)
                    : new StatistiquesPaiementsDTO.EcheancesStatut(statut, ((Number) l[1]).longValue(),
                            (BigDecimal) l[2], (BigDecimal) l[3]);
        }).toList();
    }

    // Taux de recouvrement mois par mois (mois sans échéance : montants à 0, taux null)
    private List<StatistiquesPaiementsDTO.Recouvrement> recouvrementParMois(LocalDate du, LocalDate au) {
        Map<YearMonth, BigDecimal[]> mois = new TreeMap<>();
        for (YearMonth m = YearMonth.from(du); !m.isAfter(YearMonth.from(au)); m = m.plusMonths(1)) {
            mois.put(m, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Object[] l : paiementLoyerRepository.totauxParMoisEcheance(du, au)) {
            mois.put(YearMonth.of(((Number) l[0]).intValue(), ((Number) l[1]).intValue()),
                    new BigDecimal[]{(BigDecimal) l[2], (BigDecimal) l[3]});
        }
        return mois.entrySet().stream().map(e -> new StatistiquesPaiementsDTO.Recouvrement(e.getKey().getYear(),
                e.getKey().getMonthValue(), e.getValue()[0], e.getValue()[1], taux(e.getValue()[0], e.getValue()[1])))
                .toList();
    }

    private static void ajouter(Map<YearMonth, BigDecimal[]> mois, List<Object[]> totaux, int colonne) {
        for (Object[] t : totaux) {
            YearMonth m = YearMonth.of(((Number) t[0]).intValue(), ((Number) t[1]).intValue());
            mois.computeIfAbsent(m, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO})[colonne] =
                    (BigDecimal) t[2];
        }
    }

    // Les plus anciennes d'abord (RG : impayés triés par ancienneté)
    private static Pageable parAnciennete(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by("dateEcheance", "id"));
    }

    // Une valeur contenant « ; », un guillemet ou un saut de ligne est entourée de guillemets
    private static void ligne(StringBuilder csv, String... valeurs) {
        StringJoiner ligne = new StringJoiner(";");
        for (String v : valeurs) {
            String texte = v == null ? "" : v;
            // Évite qu'un tableur n'exécute une valeur commençant par =, +, - ou @ comme une formule
            if (!texte.isEmpty() && "=+-@".indexOf(texte.charAt(0)) >= 0) {
                texte = "'" + texte;
            }
            ligne.add(texte.matches("(?s).*[;\"\r\n].*") ? '"' + texte.replace("\"", "\"\"") + '"' : texte);
        }
        csv.append(ligne).append("\r\n");
    }
}
