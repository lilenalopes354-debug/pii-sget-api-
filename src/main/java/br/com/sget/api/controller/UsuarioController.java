package br.com.sget.api.controller;

import br.com.sget.api.dto.UsuarioRequest;
import br.com.sget.api.dto.UsuarioResponse;
import br.com.sget.api.model.PerfilUsuario;
import br.com.sget.api.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.criar(request);
    }

    @PatchMapping("/{id}/perfil")
    public UsuarioResponse alterarPerfil(
            @PathVariable Long id,
            @RequestParam PerfilUsuario perfil,
            Authentication authentication) {
        return usuarioService.alterarPerfil(id, perfil, authentication.getName());
    }

    @PutMapping("/{id}/status")
    public UsuarioResponse alterarStatus(
            @PathVariable Long id,
            @RequestParam boolean ativo,
            Authentication authentication) {
        return usuarioService.alterarStatus(id, ativo, authentication.getName());
    }
}
