package br.com.sget.api.repository;

import br.com.sget.api.model.TokenRecuperacaoSenha;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface TokenRecuperacaoSenhaRepository
        extends JpaRepository<TokenRecuperacaoSenha, Long> {

    Optional<TokenRecuperacaoSenha> findByTokenHashAndUsadoFalseAndExpiraEmAfter(
            String tokenHash, Instant agora);

    void deleteAllByUsuarioId(Long usuarioId);
}
