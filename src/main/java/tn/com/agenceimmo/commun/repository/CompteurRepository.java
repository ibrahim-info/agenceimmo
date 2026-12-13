package tn.com.agenceimmo.commun.repository;

import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.commun.entity.Compteur;

public interface CompteurRepository extends JpaRepository<Compteur, String> {

    // Incrémentation atomique : deux opérations simultanées n'obtiennent jamais le même numéro
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into compteur_numero (code, dernier_numero) values (:code, 1)
            on duplicate key update dernier_numero = dernier_numero + 1""")
    void incrementer(String code);

    @Query("select c.dernierNumero from Compteur c where c.code = :code")
    int lire(String code);
}
