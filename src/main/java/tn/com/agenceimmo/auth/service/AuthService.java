package tn.com.agenceimmo.auth.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.auth.dto.ConnexionRequestDTO;
import tn.com.agenceimmo.commun.exception.ConnexionRefuseeException;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

import java.util.Set;

@Service
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String hachageFactice;

    public AuthService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.hachageFactice = passwordEncoder.encode("compte inexistant");
    }

    // Logique commune aux deux espaces : seuls les rôles autorisés changent
    @Transactional(readOnly = true)
    public Utilisateur connecter(ConnexionRequestDTO dto, Set<RoleUtilisateur> rolesAutorises) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(dto.email()).orElse(null);
        // Un mot de passe est toujours comparé, pour que la durée de réponse ne révèle pas si le compte existe
        boolean compteUtilisable = utilisateur != null && utilisateur.getMotDePasse() != null;
        String hachage = compteUtilisable ? utilisateur.getMotDePasse() : hachageFactice;
        if (!passwordEncoder.matches(dto.motDePasse(), hachage) || !compteUtilisable) {
            throw new ConnexionRefuseeException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect.");
        }
        if (!utilisateur.isActif()) {
            throw new ConnexionRefuseeException(HttpStatus.FORBIDDEN, "Ce compte est désactivé.");
        }
        if (!rolesAutorises.contains(utilisateur.getRole())) {
            throw new ConnexionRefuseeException(HttpStatus.FORBIDDEN, "Ce compte n'a pas accès à cet espace.");
        }
        return utilisateur;
    }

    @Transactional
    public void deconnecter(Long utilisateurId) {
        utilisateurRepository.findById(utilisateurId).ifPresent(Utilisateur::invaliderSessions);
    }
}
