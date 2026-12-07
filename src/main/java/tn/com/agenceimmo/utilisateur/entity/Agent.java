package tn.com.agenceimmo.utilisateur.entity;

import tn.com.agenceimmo.visite.entity.Visite;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.*;
import java.util.List;
import lombok.*;

@Entity
@Table(name = "agent")
@Getter
@Setter
@NoArgsConstructor
public class Agent extends Utilisateur {
    private String matricule;

    @OneToMany(mappedBy = "agent")
    @JsonIgnore
    private List<Visite> visites;

}

