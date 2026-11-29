package br.com.sget.api.repository;

import br.com.sget.api.model.Usuario;
import br.com.sget.api.model.PerfilUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByPerfilAndAtivoTrue(PerfilUsuario perfil);
}
