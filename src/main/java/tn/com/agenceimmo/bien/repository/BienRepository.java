package tn.com.agenceimmo.bien.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.bien.dto.RepartitionDTO;
import tn.com.agenceimmo.bien.entity.*;
import tn.com.agenceimmo.bien.entity.Bien;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BienRepository extends JpaRepository<Bien, Long>, JpaSpecificationExecutor<Bien> {

    @Override
    @EntityGraph(attributePaths = "proprietaire")
    Page<Bien> findAll(Specification<Bien> specification, Pageable pageable);

    List<Bien> findByVilleAndTypeBienAndStatut(String ville, TypeBien typeBien, StatutBien statut);

    @EntityGraph(attributePaths = "proprietaire")
    Page<Bien> findByProprietaireId(Long proprietaireId, Pageable pageable);

    boolean existsByProprietaireId(Long proprietaireId);

    @Query("""
            select new tn.com.agenceimmo.bien.dto.RepartitionDTO$ParStatut(b.statut, count(b))
            from Bien b group by b.statut""")
    List<RepartitionDTO.ParStatut> compterParStatut();

    @Query("""
            select new tn.com.agenceimmo.bien.dto.RepartitionDTO$ParVille(b.ville, count(b))
            from Bien b group by b.ville order by count(b) desc, b.ville""")
    List<RepartitionDTO.ParVille> compterParVille();

    @Query("select distinct b.ville from Bien b where b.statut = :statut order by b.ville")
    List<String> listerVilles(StatutBien statut);
    List<Bien> findByTypeOffre(String typeOffre);
}

    // Incrémentation atomique : deux créations simultanées n'obtiennent jamais le même numéro
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into compteur_reference (annee, dernier_numero) values (:annee, 1)
            on duplicate key update dernier_numero = dernier_numero + 1""")
    void incrementerCompteur(int annee);

    @Query("select c.dernierNumero from CompteurReference c where c.annee = :annee")
    int lireCompteur(int annee);
}
