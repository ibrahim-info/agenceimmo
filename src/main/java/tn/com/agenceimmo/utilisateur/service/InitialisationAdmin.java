package tn.com.agenceimmo.utilisateur.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tn.com.agenceimmo.utilisateur.dto.CompteRequestDTO;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

// Crée le premier administrateur au démarrage, à partir de ADMIN_EMAIL et ADMIN_PASSWORD.
@Component
@RequiredArgsConstructor
@Slf4j
public class InitialisationAdmin implements ApplicationRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;

    @Value("${ADMIN_EMAIL:}")
    private String email;

    @Value("${ADMIN_PASSWORD:}")
    private String motDePasse;

    @Override
    public void run(ApplicationArguments args) {
        if (utilisateurRepository.existsByRole(RoleUtilisateur.ADMIN)) {
            return;
        }
        if (email.isBlank() || motDePasse.isBlank()) {
            log.warn("Aucun administrateur : renseignez ADMIN_EMAIL et ADMIN_PASSWORD puis redémarrez.");
            return;
        }
        utilisateurService.creerComptePro(new CompteRequestDTO("AgenceImmo", "Administrateur", email, null,
                RoleUtilisateur.ADMIN, null, null, motDePasse));
        log.info("Premier administrateur créé.");
    }
}
