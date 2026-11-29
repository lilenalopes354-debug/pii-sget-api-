package br.com.sget.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SolicitacaoRecuperacaoSenha(@NotBlank @Email String email) {
}
