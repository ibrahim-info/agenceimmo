package tn.com.agenceimmo.proprietaire.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

public interface ProprietaireRepository extends JpaRepository<Proprietaire, Long> {
}

