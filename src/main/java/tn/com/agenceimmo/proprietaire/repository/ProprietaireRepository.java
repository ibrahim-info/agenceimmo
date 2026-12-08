package tn.com.agenceimmo.proprietaire.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.proprietaire.dto.ProprietaireClassementDTO;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

import java.util.Optional;

public interface ProprietaireRepository extends JpaRepository<Proprietaire, Long> {

    Optional<Proprietaire> findByEmail(String email);

    Optional<Proprietaire> findByCin(String cin);

    Optional<Proprietaire> findByMatriculeFiscal(String matriculeFiscal);

    @Query("""
            select p from Proprietaire p
            where (lower(p.nom) like lower(concat('%', :texte, '%'))
                or lower(p.prenom) like lower(concat('%', :texte, '%'))
                or lower(p.raisonSociale) like lower(concat('%', :texte, '%')))
              and (:actif is null or p.actif = :actif)""")
    Page<Proprietaire> rechercher(String texte, Boolean actif, Pageable pageable);

    @Query(value = """
            select new tn.com.agenceimmo.proprietaire.dto.ProprietaireClassementDTO(p, count(b))
            from Proprietaire p left join Bien b on b.proprietaire = p
            group by p order by count(b) desc, p.id""",
            countQuery = "select count(p) from Proprietaire p")
    Page<ProprietaireClassementDTO> classerParNombreDeBiens(Pageable pageable);
}
