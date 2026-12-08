package tn.com.agenceimmo.utilisateur.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.client.entity.Client;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.*;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UtilisateurService
{

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public Page<UtilisateurResponseDTO> rechercher(RoleUtilisateur role, Pageable pageable)
    {
        return utilisateurRepository.rechercher(role, pageable).map(UtilisateurResponseDTO::de);
    }

    public UtilisateurResponseDTO consulter(Long id)
    {
        return UtilisateurResponseDTO.de(charger(id));
    }

    @Transactional
    public UtilisateurResponseDTO inscrireClient(InscriptionRequestDTO dto)
    {
        Client client = new Client();
        client.setRole();
        appliquerIdentite(client.getUtilisateur(), dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        client.setMotDePasse();
        return UtilisateurResponseDTO.de(utilisateurRepository.save(client));
    }

    @Transactional
    public UtilisateurResponseDTO modifierProfil(Long id, ProfilRequestDTO dto)
    {
        Utilisateur utilisateur = charger(id);
        appliquerIdentite(utilisateur, dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        return UtilisateurResponseDTO.de(utilisateur);
    }

    // Les comptes clients sont créés par inscription
    @Transactional
    public UtilisateurResponseDTO creerComptePro(CompteRequestDTO dto)
    {
        Utilisateur utilisateur = switch (dto.role())
        {
            case AGENT -> new Agent();
            case ADMIN -> new Administrateur();
            case CLIENT -> throw new DonneesInvalidesException(Map.of("role", "Choisissez AGENT ou ADMIN"));
        };
        utilisateur.setRole(dto.role());
        appliquerCompte(utilisateur, dto);
        utilisateur.setMotDePasse(hacher(dto.motDePasse()));
        return UtilisateurResponseDTO.de(utilisateurRepository.save(utilisateur));
    }

    @Transactional
    public UtilisateurResponseDTO modifierCompte(Long id, CompteRequestDTO dto, Long adminId)
    {
        Utilisateur utilisateur = charger(id);
        if (utilisateur.getRole() != dto.role())
        {
            refuserSurSoiMeme(id, adminId);

            // Un agent peut devenir administrateur puis redevenir agent ; les autres profils gardent leur rôle

            if (!(utilisateur instanceof Agent) || dto.role() == RoleUtilisateur.CLIENT)
            {
                throw new RegleMetierException("Seul un compte agent peut changer de rôle, entre AGENT et ADMIN.");
            }
            utilisateur.setRole(dto.role());
        }
        appliquerCompte(utilisateur, dto);
        if (dto.motDePasse() != null)
        {
            utilisateur.setMotDePasse(hacher(dto.motDePasse()));
            utilisateur.invaliderSessions();
        }
        return UtilisateurResponseDTO.de(utilisateur);
    }

    @Transactional
    public UtilisateurResponseDTO changerActivation(Long id, boolean actif, Long adminId)
    {
        refuserSurSoiMeme(id, adminId);
        Utilisateur utilisateur = charger(id);
        utilisateur.setActif(actif);
        return UtilisateurResponseDTO.de(utilisateur);
    }

    private Utilisateur charger(Long id)
    {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable : " + id));
    }

    // Garantit qu'il reste toujours un administrateur actif
    private void refuserSurSoiMeme(Long id, Long adminId)
    {
        if (id.equals(adminId))
        {
            throw new RegleMetierException("Vous ne pouvez pas désactiver votre compte ni changer votre propre rôle.");
        }
    }

    private void appliquerCompte(Utilisateur utilisateur, CompteRequestDTO dto)
    {
        appliquerIdentite(utilisateur, dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        if (utilisateur instanceof Agent agent)
        {
            agent.setMatricule(dto.matricule());
        }
    }

    private void appliquerIdentite(Utilisateur utilisateur, String nom, String prenom, String email,
                                   String telephone)
    {
        utilisateurRepository.findByEmail(email)
                .filter(existant -> !existant.getId().equals(utilisateur.getId()))
                .ifPresent(existant ->
                {
                    throw new RegleMetierException("Un compte utilise déjà cet email.");
                });
        utilisateur.setNom(nom.trim());
        utilisateur.setPrenom(prenom.trim());
        utilisateur.setEmail(email);
        utilisateur.setTelephone(telephone);
    }

    private String hacher(String motDePasse)
    {
        // BCrypt ne prend pas en charge plus de 72 octets
        if (motDePasse == null || motDePasse.length() < 8
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72)
        {
            throw new DonneesInvalidesException(
                    Map.of("motDePasse", "Le mot de passe doit contenir entre 8 et 72 caractères"));
        }
        return passwordEncoder.encode(motDePasse);
    }
}
