package tn.com.agenceimmo.paiement.dto;

import org.springframework.format.annotation.DateTimeFormat;
import tn.com.agenceimmo.bien.entity.TypeOffre;

import java.time.LocalDate;

// Critères du journal des paiements, tous facultatifs. type : LOCATION (loyers) ou VENTE ; du / au : date du paiement.
public record JournalFiltreDTO(
        TypeOffre type,
        Long contratId,
        Long clientId,
        Long bienId,
        String numeroRecu,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au
) {

    public JournalFiltreDTO duClient(Long id) {
        return new JournalFiltreDTO(type, contratId, id, bienId, numeroRecu, du, au);
    }
}
