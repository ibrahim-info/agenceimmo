package tn.com.agenceimmo.utilisateur.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.com.agenceimmo.utilisateur.entity.Client;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByCin(String cin);
}
