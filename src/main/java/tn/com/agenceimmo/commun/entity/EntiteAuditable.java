package tn.com.agenceimmo.commun.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

// Champs d'audit communs, remplis automatiquement par Spring Data.
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class EntiteAuditable {

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime dateModification;
}
