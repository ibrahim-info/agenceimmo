package tn.com.agenceimmo.paiement.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.commun.exception.RegleMetierException;
import tn.com.agenceimmo.commun.exception.RessourceIntrouvableException;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.paiement.dto.*;
import tn.com.agenceimmo.paiement.entity.ModePaiement;
import tn.com.agenceimmo.paiement.entity.Paiement;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;
import tn.com.agenceimmo.paiement.repository.PaiementRepository;

import java.time.LocalDate;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final ContratRepository contratRepository;

    public Page<PaiementResponseDTO> rechercher(PaiementFiltreDTO filtre, Pageable pageable) {
        if (filtre.dateDebut() != null && filtre.dateFin() != null
                && filtre.dateFin().isBefore(filtre.dateDebut())) {
            throw new DonneesInvalidesException(Map.of("dateFin",
                    "La date de fin du filtre doit être postérieure à sa date de début."));
        }
        return paiementRepository.rechercher(filtre.contratId(), filtre.statut(), filtre.dateDebut(),
                filtre.dateFin(), pageable).map(PaiementResponseDTO::de);
    }

    public PaiementResponseDTO consulter(Long id) {
        return PaiementResponseDTO.de(charger(id));
    }

    @Transactional
    public PaiementResponseDTO creer(PaiementRequestDTO dto) {
        Contrat contrat = contratRepository.findById(dto.contratId())
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + dto.contratId()));
        if (contrat.getStatut() != StatutContrat.SIGNE) {
            throw new RegleMetierException("Un paiement ne peut être enregistré que pour un contrat signé.");
        }
        Paiement paiement = new Paiement();
        paiement.setContrat(contrat);
        paiement.setMontant(dto.montant());
        paiement.setDateEcheance(dto.dateEcheance());
        return PaiementResponseDTO.de(paiementRepository.save(paiement));
    }

    @Transactional
    public PaiementResponseDTO modifier(Long id, PaiementModificationDTO dto) {
        Paiement paiement = charger(id);
        verifierEnAttente(paiement);
        paiement.setMontant(dto.montant());
        paiement.setDateEcheance(dto.dateEcheance());
        return PaiementResponseDTO.de(paiement);
    }

    @Transactional
    public PaiementResponseDTO changerStatut(Long id, StatutPaiementRequestDTO dto) {
        Paiement paiement = charger(id);
        if (paiement.getStatut() == dto.statut()) {
            return PaiementResponseDTO.de(paiement);
        }
        verifierEnAttente(paiement);

        if (dto.statut() == StatutPaiement.PAYE) {
            ModePaiement mode = dto.modePaiement();
            if (mode == null) {
                throw new RegleMetierException("Le mode de paiement est obligatoire pour enregistrer un règlement.");
            }
            paiement.setModePaiement(mode);
            paiement.setDatePaiement(LocalDate.now());
        } else if (dto.statut() == StatutPaiement.ANNULE) {
            paiement.setModePaiement(null);
            paiement.setDatePaiement(null);
        } else {
            throw new RegleMetierException("Transition de statut de paiement impossible.");
        }
        paiement.setStatut(dto.statut());
        return PaiementResponseDTO.de(paiement);
    }

    @Transactional
    public void supprimer(Long id) {
        Paiement paiement = charger(id);
        verifierEnAttente(paiement);
        paiementRepository.delete(paiement);
    }

    private void verifierEnAttente(Paiement paiement) {
        if (paiement.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new RegleMetierException("Seul un paiement en attente peut être modifié ou annulé.");
        }
    }

    private Paiement charger(Long id) {
        return paiementRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable : " + id));
    }
}
