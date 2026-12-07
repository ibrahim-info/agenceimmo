package tn.com.agenceimmo.security;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

@Configuration
public class SecurityConfig {

    private static final String CLIENT = "CLIENT";
    private static final String AGENT = "AGENT";
    private static final String ADMIN = "ADMIN";

    @Bean
    SecurityFilterChain securite(HttpSecurity http, JwtService jwtService, UtilisateurRepository utilisateurRepository,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver erreurs) throws Exception {
        return http
                .authorizeHttpRequests(regles -> regles
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Public
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/catalogue/**").permitAll()
                        // Front Office
                        .requestMatchers("/api/mon-espace/**").hasRole(CLIENT)
                        // Administrateur uniquement
                        .requestMatchers("/api/utilisateurs/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/biens/*", "/api/proprietaires/*").hasRole(ADMIN)
                        // Back Office : tout le reste, y compris les futurs modules
                        .anyRequest().hasAnyRole(AGENT, ADMIN))
                .addFilterBefore(new JwtCookieFilter(jwtService, utilisateurRepository),
                        AnonymousAuthenticationFilter.class)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(CsrfConfigurer::spa)
                .cors(Customizer.withDefaults())
                .logout(AbstractHttpConfigurer::disable)
                // Les refus utilisent le même format d'erreur que le reste de l'API (GestionnaireErreurs)
                .exceptionHandling(refus -> refus
                        .authenticationEntryPoint((req, res, ex) -> erreurs.resolveException(req, res, null, ex))
                        .accessDeniedHandler((req, res, ex) -> erreurs.resolveException(req, res, null, ex)))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
