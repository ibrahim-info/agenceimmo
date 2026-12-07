package tn.com.agenceimmo.bien.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.dto.*;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.bien.repository.*;
import tn.com.agenceimmo.commun.exception.RessourceIntrouvableException;

import java.util.List;

// Catalogue public : uniquement les biens disponibles.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogueService {

    private final BienRepository bienRepository;

    public Page<CatalogueBienDTO> rechercher(BienFiltreDTO f, Pageable pageable) {
        BienFiltreDTO disponibles = new BienFiltreDTO(f.ville(), f.type(), f.offre(), f.prixMin(), f.prixMax(),
                f.surfaceMin(), f.pieces(), StatutBien.DISPONIBLE);
        return bienRepository.findAll(BienSpecifications.selon(disponibles), pageable).map(CatalogueBienDTO::de);
    }

    public CatalogueBienDTO consulter(Long id) {
        return bienRepository.findById(id)
                .filter(bien -> bien.getStatut() == StatutBien.DISPONIBLE)
                .map(CatalogueBienDTO::de)
                .orElseThrow(() -> new RessourceIntrouvableException("Ce bien n'est pas disponible."));
    }

    public List<String> villes() {
        return bienRepository.listerVilles(StatutBien.DISPONIBLE);
    }
}
