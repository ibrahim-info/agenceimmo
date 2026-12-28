package tn.com.agenceimmo.actualite.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.actualite.dto.ActualiteRequestDTO;
import tn.com.agenceimmo.actualite.dto.ActualiteResponseDTO;
import tn.com.agenceimmo.actualite.entity.Actualite;
import tn.com.agenceimmo.actualite.entity.TypeActualite;
import tn.com.agenceimmo.actualite.repository.ActualiteRepository;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;
import tn.com.agenceimmo.commun.exception.RessourceIntrouvableException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActualiteService {

    // Nombre maximum affiché sur la page d'accueil
    private static final int MAX_ACCUEIL = 5;

    private final ActualiteRepository actualiteRepository;

    public List<ActualiteResponseDTO> enLigne() {
        return actualiteRepository.enLigne(LocalDate.now(), Limit.of(MAX_ACCUEIL)).stream()
                .map(ActualiteResponseDTO::de).toList();
    }

    public Page<ActualiteResponseDTO> lister(Pageable pageable) {
        return actualiteRepository.findAll(pageable).map(ActualiteResponseDTO::de);
    }

    public ActualiteResponseDTO consulter(Long id) {
        return ActualiteResponseDTO.de(charger(id));
    }

    @Transactional
    public ActualiteResponseDTO creer(ActualiteRequestDTO dto) {
        Actualite actualite = new Actualite();
        appliquer(dto, actualite);
        return ActualiteResponseDTO.de(actualiteRepository.save(actualite));
    }

    @Transactional
    public ActualiteResponseDTO modifier(Long id, ActualiteRequestDTO dto) {
        Actualite actualite = charger(id);
        appliquer(dto, actualite);
        return ActualiteResponseDTO.de(actualite);
    }

    @Transactional
    public void supprimer(Long id) {
        actualiteRepository.delete(charger(id));
    }

    private Actualite charger(Long id) {
        return actualiteRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Actualité introuvable : " + id));
    }

    private void appliquer(ActualiteRequestDTO dto, Actualite actualite) {
        boolean evenement = dto.type() == TypeActualite.EVENEMENT;
        String lieu = nettoyer(dto.lieu());
        if (evenement) {
            verifierEvenement(dto, lieu);
        }
        actualite.setType(dto.type());
        actualite.setTitre(dto.titre().trim());
        actualite.setTexte(dto.texte().trim());
        actualite.setDateDebut(evenement ? dto.dateDebut() : null);
        actualite.setDateFin(evenement ? dto.dateFin() : null);
        actualite.setLieu(evenement ? lieu : null);
        actualite.setInfosPratiques(evenement ? nettoyer(dto.infosPratiques()) : null);
        actualite.setPubliee(dto.publiee());
    }

    private void verifierEvenement(ActualiteRequestDTO dto, String lieu) {
        Map<String, String> erreurs = new TreeMap<>();
        if (dto.dateDebut() == null) {
            erreurs.put("dateDebut", "La date d'un événement est obligatoire");
        } else if (dto.dateFin() != null && dto.dateFin().isBefore(dto.dateDebut())) {
            erreurs.put("dateFin", "La date de fin ne peut pas précéder la date de début");
        }
        if (lieu == null) {
            erreurs.put("lieu", "Le lieu d'un événement est obligatoire");
        }
        if (!erreurs.isEmpty()) {
            throw new DonneesInvalidesException(erreurs);
        }
    }

    private String nettoyer(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}
