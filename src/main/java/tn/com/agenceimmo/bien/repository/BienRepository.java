package tn.com.agenceimmo.bien.repository;


import tn.com.agenceimmo.bien.entity.Bien;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BienRepository extends JpaRepository<Bien, Long> {
    List<Bien> findByVilleContainingIgnoreCaseAndStatut(String ville, String statut);
    List<Bien> findByTypeOffre(String typeOffre);
}

