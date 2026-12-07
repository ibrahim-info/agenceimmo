package tn.com.agenceimmo.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

import java.io.IOException;

/**
 * Authentifie la requête à partir du cookie. Le compte est relu en base à chaque fois :
 * une désactivation ou un changement de rôle s'applique donc immédiatement.
 */
@RequiredArgsConstructor
public class JwtCookieFilter extends OncePerRequestFilter {

    public static final String COOKIE = "AGENCEIMMO_SESSION";

    private final JwtService jwtService;
    private final UtilisateurRepository utilisateurRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Cookie cookie = WebUtils.getCookie(request, COOKIE);
        if (cookie != null) {
            jwtService.lire(cookie.getValue())
                    .flatMap(jeton -> utilisateurRepository.findById(jeton.utilisateurId())
                            .filter(u -> u.isActif() && u.getVersionSession() == jeton.versionSession()))
                    .ifPresent(this::authentifier);
        }
        chain.doFilter(request, response);
    }

    private void authentifier(Utilisateur utilisateur) {
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new UtilisateurConnecte(utilisateur.getId(), utilisateur.getRole()), null,
                AuthorityUtils.createAuthorityList("ROLE_" + utilisateur.getRole())));
        SecurityContextHolder.setContext(contexte);
    }
}
