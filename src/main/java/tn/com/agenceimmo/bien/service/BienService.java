package tn.com.agenceimmo.bien.service;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import tn.com.agenceimmo.proprietaire.repository.ProprietaireRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BienService {
    private final BienRepository bienRepository;
    private final ProprietaireRepository proprietaireRepository;

    public List<Bien> getAllBiens() {
        return bienRepository.findAll();
    }

    public Bien creerBien(Bien bien, Long proprietaireId) {
        Proprietaire proprietaire = proprietaireRepository.findById(proprietaireId)
                .orElseThrow(() -> new RuntimeException("Propriétaire introuvable"));
        bien.setProprietaire(proprietaire);
        bien.setStatut("DISPONIBLE");
        return bienRepository.save(bien);
    }

    public void supprimerBien(Long id) {
        bienRepository.deleteById(id);
    }
}

