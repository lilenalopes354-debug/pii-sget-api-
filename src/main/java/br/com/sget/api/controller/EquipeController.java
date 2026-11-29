package br.com.sget.api.controller;

import br.com.sget.api.dto.EquipeRequest;
import br.com.sget.api.model.Equipe;
import br.com.sget.api.repository.EquipeRepository;
import br.com.sget.api.repository.EscalaRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/equipes")
public class EquipeController {

    private final EquipeRepository equipeRepository;
    private final EscalaRepository escalaRepository;

    public EquipeController(EquipeRepository equipeRepository, EscalaRepository escalaRepository) {
        this.equipeRepository = equipeRepository;
        this.escalaRepository = escalaRepository;
    }

    @GetMapping
    public List<Equipe> listar() {
        return equipeRepository.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Equipe criar(@Valid @RequestBody EquipeRequest request) {
        String nome = request.nome().trim();
        if (equipeRepository.existsByNomeIgnoreCase(nome)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome");
        }

        Equipe equipe = new Equipe();
        equipe.setNome(nome);
        equipe.setDescricao(request.descricao() == null ? null : request.descricao().trim());

        try {
            return equipeRepository.saveAndFlush(equipe);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome", exception);
        }
    }

    @PutMapping("/{id}")
    public Equipe atualizar(@PathVariable Long id, @Valid @RequestBody EquipeRequest request) {
        Equipe equipe = equipeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipe não encontrada"));
        String nome = request.nome().trim();
        if (equipeRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome");
        }

        equipe.setNome(nome);
        equipe.setDescricao(request.descricao() == null ? null : request.descricao().trim());
        try {
            return equipeRepository.saveAndFlush(equipe);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome", exception);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        if (!equipeRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipe não encontrada");
        }
        if (escalaRepository.existsByEquipe_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível excluir uma equipe que possui escalas cadastradas");
        }
        equipeRepository.deleteById(id);
    }
}