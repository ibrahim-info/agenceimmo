package tn.com.agenceimmo.utilisateur.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.utilisateur.dto.*;
import tn.com.agenceimmo.utilisateur.entity.*;
import tn.com.agenceimmo.utilisateur.repository.ClientRepository;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;
import tn.com.agenceimmo.visite.repository.VisiteRepository;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UtilisateurService {

    // Mot de passe donné par l'administrateur à un compte réinitialisé ; son titulaire le change ensuite
    public static final String MOT_DE_PASSE_REINITIALISE = "12345678";

    private final UtilisateurRepository utilisateurRepository;
    private final ClientRepository clientRepository;
    private final VisiteRepository visiteRepository;
    private final ContratRepository contratRepository;
    private final PasswordEncoder passwordEncoder;

    public Page<UtilisateurResponseDTO> rechercher(RoleUtilisateur role, Pageable pageable) {
        return utilisateurRepository.rechercher(role, pageable).map(UtilisateurResponseDTO::de);
    }

    public Page<UtilisateurResponseDTO> rechercher(RoleUtilisateur role, String texte, Pageable pageable) {
        String recherche = texte == null || texte.isBlank() ? null : texte.trim();
        return utilisateurRepository.rechercher(role, recherche, pageable).map(UtilisateurResponseDTO::de);
    }

    public UtilisateurResponseDTO consulter(Long id) {
        return UtilisateurResponseDTO.de(charger(id));
    }

    @Transactional
    public UtilisateurResponseDTO inscrireClient(InscriptionRequestDTO dto) {
        Client client = new Client();
        client.setRole(RoleUtilisateur.CLIENT);
        appliquerIdentite(client, dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        appliquerCin(client, dto.cin());
        client.setMotDePasse(hacher(dto.motDePasse()));
        return UtilisateurResponseDTO.de(utilisateurRepository.save(client));
    }

    @Transactional
    public UtilisateurResponseDTO modifierProfil(Long id, ProfilRequestDTO dto) {
        Utilisateur utilisateur = charger(id);
        appliquerIdentite(utilisateur, dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        if (utilisateur instanceof Client client) {
            appliquerCin(client, dto.cin());
        }
        return UtilisateurResponseDTO.de(utilisateur);
    }

    public UtilisateurResponseDTO consulterClient(Long id) {
        return UtilisateurResponseDTO.de(chargerClient(id));
    }

    // Fiche d'un client modifiée par l'agence : seul un compte client est accepté, jamais un compte professionnel
    @Transactional
    public UtilisateurResponseDTO modifierClient(Long id, ProfilRequestDTO dto) {
        return modifierProfil(chargerClient(id).getId(), dto);
    }

    // RG-C3 : un client ayant une visite ou un contrat est désactivé au lieu d'être supprimé
    @Transactional
    public void supprimerClient(Long id) {
        Client client = chargerClient(id);
        if (visiteRepository.existsByClientId(id) || contratRepository.existsByClientId(id)) {
            client.setActif(false);
        } else {
            clientRepository.delete(client);
        }
    }

    // Les comptes clients sont créés par inscription, ou par l'agence (voir ClientController)
    @Transactional
    public UtilisateurResponseDTO creerComptePro(CompteRequestDTO dto) {
        Utilisateur utilisateur = switch (dto.role()) {
            case AGENT -> new Agent();
            case ADMIN -> new Administrateur();
            case DIRECTEUR -> new Directeur();
            case CLIENT -> throw new DonneesInvalidesException(Map.of("role", "Choisissez AGENT, ADMIN ou DIRECTEUR"));
        };
        utilisateur.setRole(dto.role());
        appliquerCompte(utilisateur, dto);
        utilisateur.setMotDePasse(hacher(dto.motDePasse()));
        return UtilisateurResponseDTO.de(utilisateurRepository.save(utilisateur));
    }

    @Transactional
    public UtilisateurResponseDTO modifierCompte(Long id, CompteRequestDTO dto, Long adminId) {
        Utilisateur utilisateur = charger(id);
        if (utilisateur.getRole() != dto.role()) {
            refuserSurSoiMeme(id, adminId);
            // Un agent peut devenir administrateur puis redevenir agent ; les autres profils gardent leur rôle
            if (!(utilisateur instanceof Agent) || dto.role() == RoleUtilisateur.CLIENT) {
                throw new RegleMetierException("Seul un compte agent peut changer de rôle, entre AGENT et ADMIN.");
            }
            utilisateur.setRole(dto.role());
        }
        // Le mot de passe éventuellement envoyé est ignoré : voir reinitialiserMotDePasse
        appliquerCompte(utilisateur, dto);
        return UtilisateurResponseDTO.de(utilisateur);
    }

    // L'administrateur ne choisit pas le mot de passe d'un autre : il le remet à la valeur par défaut
    @Transactional
    public UtilisateurResponseDTO reinitialiserMotDePasse(Long id, Long adminId) {
        if (id.equals(adminId)) {
            throw new RegleMetierException("Pour changer votre propre mot de passe, passez par votre profil.");
        }
        Utilisateur utilisateur = charger(id);
        utilisateur.setMotDePasse(hacher(MOT_DE_PASSE_REINITIALISE));
        utilisateur.invaliderSessions();
        return UtilisateurResponseDTO.de(utilisateur);
    }

    // Le titulaire du compte change son mot de passe ; ses autres sessions sont fermées
    @Transactional
    public Utilisateur changerMotDePasse(Long id, MotDePasseRequestDTO dto) {
        Utilisateur utilisateur = charger(id);
        if (!passwordEncoder.matches(dto.motDePasseActuel(), utilisateur.getMotDePasse())) {
            throw new DonneesInvalidesException(Map.of("motDePasseActuel", "Le mot de passe actuel est incorrect"));
        }
        utilisateur.setMotDePasse(hacher(dto.motDePasse()));
        utilisateur.invaliderSessions();
        return utilisateur;
    }

    @Transactional
    public UtilisateurResponseDTO changerActivation(Long id, boolean actif, Long adminId) {
        refuserSurSoiMeme(id, adminId);
        Utilisateur utilisateur = charger(id);
        utilisateur.setActif(actif);
        return UtilisateurResponseDTO.de(utilisateur);
    }

    private Utilisateur charger(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable : " + id));
    }

    private Client chargerClient(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Client introuvable : " + id));
    }

    // Garantit qu'il reste toujours un administrateur actif
    private void refuserSurSoiMeme(Long id, Long adminId) {
        if (id.equals(adminId)) {
            throw new RegleMetierException("Vous ne pouvez pas désactiver votre compte ni changer votre propre rôle.");
        }
    }

    private void appliquerCompte(Utilisateur utilisateur, CompteRequestDTO dto) {
        appliquerIdentite(utilisateur, dto.nom(), dto.prenom(), dto.email(), dto.telephone());
        if (utilisateur instanceof Agent agent) {
            // Un agent devenu administrateur garde sa date d'embauche si elle n'est pas renvoyée
            if (dto.role() == RoleUtilisateur.AGENT && dto.dateEmbauche() == null) {
                throw new DonneesInvalidesException(Map.of("dateEmbauche", "La date d'embauche d'un agent est obligatoire"));
            }
            agent.setMatricule(dto.matricule());
            if (dto.dateEmbauche() != null) {
                agent.setDateEmbauche(dto.dateEmbauche());
            }
        }
    }

    private void appliquerIdentite(Utilisateur utilisateur, String nom, String prenom, String email,
            String telephone) {
        utilisateurRepository.findByEmail(email)
                .filter(existant -> !existant.getId().equals(utilisateur.getId()))
                .ifPresent(existant -> {
                    throw new RegleMetierException("Un compte utilise déjà cet email.");
                });
        utilisateur.setNom(nom.trim());
        utilisateur.setPrenom(prenom.trim());
        utilisateur.setEmail(email);
        utilisateur.setTelephone(telephone);
    }

    // CIN obligatoire et unique parmi les clients (format vérifié par la validation du DTO)
    private void appliquerCin(Client client, String cin) {
        if (cin == null || cin.isBlank()) {
            throw new DonneesInvalidesException(Map.of("cin", "Le CIN est obligatoire"));
        }
        clientRepository.findByCin(cin)
                .filter(existant -> !existant.getId().equals(client.getId()))
                .ifPresent(existant -> {
                    throw new DonneesInvalidesException(Map.of("cin", "Ce CIN est déjà utilisé par un autre compte"));
                });
        client.setCin(cin);
    }

    private String hacher(String motDePasse) {
        // BCrypt ne prend pas en charge plus de 72 octets
        if (motDePasse == null || motDePasse.length() < 8
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DonneesInvalidesException(
                    Map.of("motDePasse", "Le mot de passe doit contenir entre 8 et 72 caractères"));
        }
        return passwordEncoder.encode(motDePasse);
    }
}
