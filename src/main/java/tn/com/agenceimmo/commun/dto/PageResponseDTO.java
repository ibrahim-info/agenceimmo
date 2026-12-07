package tn.com.agenceimmo.commun.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponseDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponseDTO<T> de(Page<T> page) {
        return new PageResponseDTO<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
