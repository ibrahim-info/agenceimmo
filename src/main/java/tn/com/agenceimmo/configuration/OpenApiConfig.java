package tn.com.agenceimmo.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.com.agenceimmo.security.UtilisateurConnecte;

// Présentation de l'API dans Swagger (http://localhost:8081/swagger-ui.html)
@Configuration
public class OpenApiConfig {

    // L'utilisateur connecté vient de la session : ce n'est pas un paramètre à saisir
    static {
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(UtilisateurConnecte.class);
    }

    @Bean
    OpenAPI documentationApi() {
        return new OpenAPI().info(new Info().title("API SweetSpace").version("1.0").description("""
                Plateforme de gestion immobilière.

                **Se connecter** : ouvrir « 01. Connexion », puis `POST /api/auth/pro/login` (agent, administrateur,
                directeur) ou `POST /api/auth/client/login` (client), cliquer sur *Try it out*, saisir l'email et le mot
                de passe, puis *Execute*. La session est gardée dans un cookie : les autres routes sont alors accessibles
                selon le rôle.

                **Erreurs** : 400 données invalides, 401 non connecté, 403 droit manquant, 404 introuvable,
                409 règle de gestion non respectée."""));
    }
}
