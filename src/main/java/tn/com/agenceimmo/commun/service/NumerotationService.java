package tn.com.agenceimmo.commun.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.commun.repository.CompteurRepository;

import java.time.Year;

// Numéros uniques au format PREFIXE-AAAA-NNNNN (contrats : CTR, reçus : REC).
@Service
@RequiredArgsConstructor
public class NumerotationService {

    private final CompteurRepository compteurRepository;

    // Exécuté dans la transaction de l'appelant : en cas d'échec, le numéro n'est pas consommé
    @Transactional(propagation = Propagation.MANDATORY)
    public String prochainNumero(String prefixe) {
        String code = prefixe + "-" + Year.now().getValue();
        compteurRepository.incrementer(code);
        return String.format("%s-%05d", code, compteurRepository.lire(code));
    }
}
