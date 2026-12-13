package tn.com.agenceimmo.tableaubord.dto;

import tn.com.agenceimmo.bien.dto.RepartitionDTO;
import tn.com.agenceimmo.bien.entity.TypeOffre;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Données du tableau de bord de l'espace professionnel.
 * - indicateurs : compteurs à ce jour ;
 * - parStatut, parVille, parOffre : répartition actuelle des biens ;
 * - annoncesParMois, visitesParMois : séries mensuelles sur la période demandée (mois sans activité inclus, à 0).
 */
public record TableauBordDTO(
        Indicateurs indicateurs,
        List<RepartitionDTO.ParStatut> parStatut,
        List<RepartitionDTO.ParVille> parVille,
        List<ParOffre> parOffre,
        LocalDate du,
        LocalDate au,
        List<AnnoncesMois> annoncesParMois,
        List<VisitesMois> visitesParMois
) {

    public record Indicateurs(long biens, long biensDisponibles, long visitesProgrammees, long contratsActifs, long clients) {
    }

    public record ParOffre(TypeOffre offre, long total) {
    }

    // Nombre de biens mis en ligne pendant le mois
    public record AnnoncesMois(int annee, int mois, long total) {
    }

    // Nombre de visites du mois (date de la visite), par statut
    public record VisitesMois(int annee, int mois, Map<String, Long> parStatut) {
    }

    // Ligne brute des requêtes groupées par mois
    public record CompteMois(Integer annee, Integer mois, Object cle, Long total) {
    }
}
