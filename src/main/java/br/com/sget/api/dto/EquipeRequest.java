package br.com.sget.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipeRequest(
        @NotBlank @Size(max = 100) String nome,
        @Size(max = 255) String descricao) {
}
