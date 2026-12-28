package tn.com.agenceimmo.actualite.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.com.agenceimmo.actualite.entity.Actualite;

import java.time.LocalDate;
import java.util.List;

public interface ActualiteRepository extends JpaRepository<Actualite, Long> {

    // Publiées et non passées : les événements les plus proches d'abord, puis les actualités récentes
    @Query("""
            select a from Actualite a
            where a.publiee = true
              and (a.dateDebut is null or coalesce(a.dateFin, a.dateDebut) >= :aujourdhui)
            order by case when a.dateDebut is null then 1 else 0 end, a.dateDebut, a.id desc""")
    List<Actualite> enLigne(LocalDate aujourdhui, Limit limite);
}
