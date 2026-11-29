package br.com.sget.api.service;

import br.com.sget.api.dto.UsuarioRequest;
import br.com.sget.api.dto.UsuarioResponse;
import br.com.sget.api.model.PerfilUsuario;
import br.com.sget.api.model.Usuario;
import br.com.sget.api.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse criar(UsuarioRequest request) {
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }
        PerfilUsuario perfil = request.perfil() == null ? PerfilUsuario.USUARIO : request.perfil();
        Usuario usuario = new Usuario(request.nome().trim(), email,
                passwordEncoder.encode(request.senha()), perfil);
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    public UsuarioResponse alterarPerfil(Long id, PerfilUsuario perfil, String emailAtual) {
        Usuario usuario = buscar(id);
        impedirAlteracaoPropria(usuario, emailAtual);
        if (usuario.getPerfil() == PerfilUsuario.ADMIN && perfil != PerfilUsuario.ADMIN
                && usuario.isAtivo() && usuarioRepository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível remover o último administrador ativo");
        }
        usuario.alterarPerfil(perfil);
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    public UsuarioResponse alterarStatus(Long id, boolean ativo, String emailAtual) {
        Usuario usuario = buscar(id);
        impedirAlteracaoPropria(usuario, emailAtual);
        if (!ativo && usuario.isAtivo() && usuario.getPerfil() == PerfilUsuario.ADMIN
                && usuarioRepository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível desativar o último administrador ativo");
        }
        if (ativo) {
            usuario.ativar();
        } else {
            usuario.desativar();
        }
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }

    private void impedirAlteracaoPropria(Usuario usuario, String emailAtual) {
        if (usuario.getEmail().equalsIgnoreCase(emailAtual)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é permitido alterar o próprio perfil ou status");
        }
    }
}
