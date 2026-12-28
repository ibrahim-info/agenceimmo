package tn.com.agenceimmo.bien.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tn.com.agenceimmo.bien.dto.*;
import tn.com.agenceimmo.bien.entity.*;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.bien.repository.BienSpecifications;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import tn.com.agenceimmo.proprietaire.repository.ProprietaireRepository;
import tn.com.agenceimmo.visite.repository.VisiteRepository;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BienService {

    private static final int PHOTOS_MAX = 10;

    private final BienRepository bienRepository;
    private final ProprietaireRepository proprietaireRepository;
    private final ContratRepository contratRepository;
    private final VisiteRepository visiteRepository;
    private final StockagePhotoService stockagePhotoService;
    private final EmplacementCarteService emplacementCarteService;

    public Page<BienResponseDTO> rechercher(BienFiltreDTO filtre, Pageable pageable) {
        return bienRepository.findAll(BienSpecifications.selon(filtre), pageable).map(BienResponseDTO::de);
    }

    public BienResponseDTO consulter(Long id) {
        return BienResponseDTO.de(charger(id));
    }

    public RepartitionDTO repartition() {
        return new RepartitionDTO(bienRepository.compterParStatut(), bienRepository.compterParVille());
    }

    @Transactional
    public BienResponseDTO creer(BienRequestDTO dto) {
        Bien bien = new Bien();
        appliquer(dto, bien);
        bien.setReference(genererReference());
        return BienResponseDTO.de(bienRepository.save(bien));
    }

    @Transactional
    public BienResponseDTO modifier(Long id, BienRequestDTO dto) {
        Bien bien = charger(id);
        appliquer(dto, bien);
        return BienResponseDTO.de(bien);
    }

    // RG-B5
    @Transactional
    public BienResponseDTO changerStatut(Long id, StatutBien nouveauStatut) {
        Bien bien = charger(id);
        changerStatut(bien, nouveauStatut);
        return BienResponseDTO.de(bien);
    }

    @Transactional
    public BienResponseDTO ajouterPhoto(Long id, String url) {
        Bien bien = charger(id);
        if (bien.getPhotos().contains(url)) {
            throw new RegleMetierException("Cette photo est déjà associée au bien.");
        }
        verifierNombrePhotos(bien);
        bien.getPhotos().add(url);
        return BienResponseDTO.de(bien);
    }

    // Photo choisie sur l'ordinateur : enregistrée sur le serveur, puis ajoutée comme une photo par URL
    @Transactional
    public BienResponseDTO ajouterPhoto(Long id, MultipartFile fichier) {
        Bien bien = charger(id);
        verifierNombrePhotos(bien);
        bien.getPhotos().add(stockagePhotoService.enregistrer(fichier));
        return BienResponseDTO.de(bien);
    }

    private void verifierNombrePhotos(Bien bien) {
        if (bien.getPhotos().size() >= PHOTOS_MAX) {
            throw new RegleMetierException("Un bien ne peut pas avoir plus de " + PHOTOS_MAX + " photos.");
        }
    }

    @Transactional
    public BienResponseDTO retirerPhoto(Long id, String url) {
        Bien bien = charger(id);
        if (!bien.getPhotos().remove(url)) {
            throw new RessourceIntrouvableException("Cette photo n'est pas associée au bien.");
        }
        stockagePhotoService.supprimer(url);
        return BienResponseDTO.de(bien);
    }

    // RG-B6 : avec un historique, le bien est retiré du marché au lieu d'être supprimé
    @Transactional
    public void supprimer(Long id) {
        Bien bien = charger(id);
        if (possedeHistorique(bien)) {
            // Déjà retiré (possible avec des visites ou un ancien contrat) : rien à faire
            if (bien.getStatut() != StatutBien.RETIRE) {
                changerStatut(bien, StatutBien.RETIRE);
            }
        } else {
            bien.getPhotos().forEach(stockagePhotoService::supprimer);
            bienRepository.delete(bien);
        }
    }

    // Un contrat ou une visite (même une simple demande) font partie de l'historique du bien
    private boolean possedeHistorique(Bien bien) {
        return switch (bien.getStatut()) {
            case RESERVE, VENDU, LOUE -> true;
            case DISPONIBLE, RETIRE -> contratRepository.existsByBienId(bien.getId())
                    || visiteRepository.existsByBienId(bien.getId());
        };
    }

    private void changerStatut(Bien bien, StatutBien nouveauStatut) {
        if (!bien.getStatut().transitionsManuelles().contains(nouveauStatut)) {
            throw new RegleMetierException("Un bien au statut " + bien.getStatut()
                    + " ne peut pas passer au statut " + nouveauStatut + ".");
        }
        bien.setStatut(nouveauStatut);
    }

    private Bien charger(Long id) {
        return bienRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Bien introuvable : " + id));
    }

    // RG-B1
    private String genererReference() {
        int annee = Year.now().getValue();
        bienRepository.incrementerCompteur(annee);
        return String.format("BIEN-%d-%04d", annee, bienRepository.lireCompteur(annee));
    }

    private void appliquer(BienRequestDTO dto, Bien bien) {
        boolean vente = dto.typeOffre() == TypeOffre.VENTE;
        if (vente) {
            verifierMontant("prixVente", "Le prix de vente", dto.prixVente());
        } else {
            verifierMontant("loyerMensuel", "Le loyer mensuel", dto.loyerMensuel());
        }
        if (bien.getProprietaire() == null || !bien.getProprietaire().getId().equals(dto.proprietaireId())) {
            bien.setProprietaire(chargerProprietaireActif(dto.proprietaireId()));
        }
        bien.setTypeBien(dto.typeBien());
        bien.setTypeOffre(dto.typeOffre());
        bien.setTitre(dto.titre());
        bien.setDescription(dto.description());
        bien.setAdresse(dto.adresse());
        bien.setVille(dto.ville().trim());
        bien.setCodePostal(dto.codePostal());
        bien.setEmplacement(emplacementCarteService.normaliser(dto.emplacement()));
        bien.setSuperficie(dto.superficie());
        bien.setNombrePieces(dto.nombrePieces());
        bien.setNombreChambres(dto.nombreChambres());
        bien.setEtage(dto.etage());
        bien.setNombreSallesBain(dto.nombreSallesBain());
        bien.getEquipements().clear();
        if (dto.equipements() != null) {
            bien.getEquipements().addAll(dto.equipements());
        }
        bien.setOpportunite(Boolean.TRUE.equals(dto.opportunite()));
        bien.setPrestige(Boolean.TRUE.equals(dto.prestige()));
        bien.setPrixVente(vente ? dto.prixVente() : null);
        bien.setLoyerMensuel(vente ? null : dto.loyerMensuel());
        if (dto.dateMiseEnLigne() != null) {
            bien.setDateMiseEnLigne(dto.dateMiseEnLigne());
        }
    }

    // RG-B3
    private void verifierMontant(String champ, String libelle, BigDecimal montant) {
        if (montant == null || montant.signum() <= 0) {
            throw new DonneesInvalidesException(
                    Map.of(champ, libelle + " est obligatoire et doit être strictement positif"));
        }
    }

    // RG-B2 et RG-P4
    private Proprietaire chargerProprietaireActif(Long id) {
        Proprietaire proprietaire = proprietaireRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Propriétaire introuvable : " + id));
        if (!proprietaire.isActif()) {
            throw new RegleMetierException("Ce propriétaire est inactif : aucun bien ne peut lui être rattaché.");
        }
        return proprietaire;
    }
}
