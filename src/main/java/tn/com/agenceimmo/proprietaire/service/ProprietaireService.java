package tn.com.agenceimmo.proprietaire.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.dto.BienResponseDTO;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.proprietaire.dto.*;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import tn.com.agenceimmo.proprietaire.entity.TypePersonne;
import tn.com.agenceimmo.proprietaire.repository.ProprietaireRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProprietaireService {

    private static final Set<String> TRIS_AUTORISES = Set.of("id", "typePersonne", "nom", "prenom", "raisonSociale",
            "email", "telephone", "actif", "dateInscription");

    private final ProprietaireRepository proprietaireRepository;
    private final BienRepository bienRepository;

    public Page<ProprietaireResponseDTO> rechercher(String texte, Boolean actif, Pageable pageable) {
        return proprietaireRepository.rechercher(texte.trim(), actif, avecTriVerifie(pageable)).map(ProprietaireResponseDTO::de);
    }

    public Page<ProprietaireClassementDTO> classement(Pageable pageable) {
        return proprietaireRepository.classerParNombreDeBiens(pageable);
    }

    public ProprietaireResponseDTO consulter(Long id) {
        return ProprietaireResponseDTO.de(charger(id));
    }

    public Page<BienResponseDTO> biens(Long id, Pageable pageable) {
        charger(id);
        return bienRepository.findByProprietaireId(id, pageable).map(BienResponseDTO::de);
    }

    @Transactional
    public ProprietaireResponseDTO creer(ProprietaireRequestDTO dto) {
        Proprietaire proprietaire = new Proprietaire();
        appliquer(dto, proprietaire);
        return ProprietaireResponseDTO.de(proprietaireRepository.save(proprietaire));
    }

    @Transactional
    public ProprietaireResponseDTO modifier(Long id, ProprietaireRequestDTO dto) {
        Proprietaire proprietaire = charger(id);
        appliquer(dto, proprietaire);
        return ProprietaireResponseDTO.de(proprietaire);
    }

    @Transactional
    public ProprietaireResponseDTO changerActivation(Long id, boolean actif) {
        Proprietaire proprietaire = charger(id);
        proprietaire.setActif(actif);
        return ProprietaireResponseDTO.de(proprietaire);
    }

    // RG-P3 : un propriétaire ayant au moins un bien est désactivé au lieu d'être supprimé
    @Transactional
    public void supprimer(Long id) {
        Proprietaire proprietaire = charger(id);
        if (bienRepository.existsByProprietaireId(id)) {
            proprietaire.setActif(false);
        } else {
            proprietaireRepository.delete(proprietaire);
        }
    }

    // La recherche est une requête JPQL : Spring Data n'y vérifie pas le tri, et Hibernate échouerait (erreur 500).
    // Seuls la colonne et le sens sont gardés : « ignorecase » échoue sur une colonne qui n'est pas du texte.
    private Pageable avecTriVerifie(Pageable pageable) {
        List<Sort.Order> tri = new ArrayList<>();
        for (Sort.Order critere : pageable.getSort()) {
            if (!TRIS_AUTORISES.contains(critere.getProperty())) {
                throw new DonneesInvalidesException(
                        Map.of("sort", "Critère de tri inconnu : " + critere.getProperty()));
            }
            tri.add(new Sort.Order(critere.getDirection(), critere.getProperty()));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(tri));
    }

    private Proprietaire charger(Long id) {
        return proprietaireRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Propriétaire introuvable : " + id));
    }

    private void appliquer(ProprietaireRequestDTO dto, Proprietaire proprietaire) {
        boolean physique = dto.typePersonne() == TypePersonne.PHYSIQUE;
        String nom = physique ? nettoyer(dto.nom()) : null;
        String prenom = physique ? nettoyer(dto.prenom()) : null;
        String cin = physique ? dto.cin() : null;
        String raisonSociale = physique ? null : nettoyer(dto.raisonSociale());
        String matriculeFiscal = physique ? null : nettoyer(dto.matriculeFiscal());
        String email = nettoyer(dto.email());

        verifierIdentite(physique, nom, prenom, raisonSociale);
        verifierUnicite(proprietaire.getId(), email, cin, matriculeFiscal);

        proprietaire.setTypePersonne(dto.typePersonne());
        proprietaire.setNom(nom);
        proprietaire.setPrenom(prenom);
        proprietaire.setCin(cin);
        proprietaire.setRaisonSociale(raisonSociale);
        proprietaire.setMatriculeFiscal(matriculeFiscal);
        proprietaire.setEmail(email);
        proprietaire.setTelephone(dto.telephone());
        proprietaire.setAdresse(nettoyer(dto.adresse()));
    }

    private void verifierIdentite(boolean physique, String nom, String prenom, String raisonSociale) {
        Map<String, String> erreurs = new TreeMap<>();
        if (physique && nom == null) {
            erreurs.put("nom", "Le nom est obligatoire pour une personne physique");
        }
        if (physique && prenom == null) {
            erreurs.put("prenom", "Le prénom est obligatoire pour une personne physique");
        }
        if (!physique && raisonSociale == null) {
            erreurs.put("raisonSociale", "La raison sociale est obligatoire pour une personne morale");
        }
        if (!erreurs.isEmpty()) {
            throw new DonneesInvalidesException(erreurs);
        }
    }

    // RG-P1
    private void verifierUnicite(Long id, String email, String cin, String matriculeFiscal) {
        if (email != null) {
            refuserDoublon(proprietaireRepository.findByEmail(email), id, "cet email");
        }
        if (cin != null) {
            refuserDoublon(proprietaireRepository.findByCin(cin), id, "ce CIN");
        }
        if (matriculeFiscal != null) {
            refuserDoublon(proprietaireRepository.findByMatriculeFiscal(matriculeFiscal), id, "ce matricule fiscal");
        }
    }

    private void refuserDoublon(Optional<Proprietaire> existant, Long id, String champ) {
        if (existant.isPresent() && !existant.get().getId().equals(id)) {
            throw new RegleMetierException("Un propriétaire utilise déjà " + champ + ".");
        }
    }

    // Une chaîne vide est enregistrée comme une absence de valeur
    private String nettoyer(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}
