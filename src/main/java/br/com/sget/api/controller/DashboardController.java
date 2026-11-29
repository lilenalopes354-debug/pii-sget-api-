package br.com.sget.api.controller;

import br.com.sget.api.dto.DashboardSummary;
import br.com.sget.api.repository.ColaboradorRepository;
import br.com.sget.api.repository.EquipeRepository;
import br.com.sget.api.repository.EscalaRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final EscalaRepository escalaRepository;
    private final EquipeRepository equipeRepository;
    private final ColaboradorRepository colaboradorRepository;

    public DashboardController(
            EscalaRepository escalaRepository,
            EquipeRepository equipeRepository,
            ColaboradorRepository colaboradorRepository) {
        this.escalaRepository = escalaRepository;
        this.equipeRepository = equipeRepository;
        this.colaboradorRepository = colaboradorRepository;
    }

    @GetMapping("/summary")
    public DashboardSummary resumo() {
        return new DashboardSummary(
                escalaRepository.count(),
                equipeRepository.count(),
                colaboradorRepository.count());
    }
}
