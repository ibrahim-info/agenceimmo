package tn.com.agenceimmo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// Les comptes viennent de la base : pas d'utilisateur généré par Spring Security
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AgenceImmoApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgenceImmoApplication.class, args);
    }

}
