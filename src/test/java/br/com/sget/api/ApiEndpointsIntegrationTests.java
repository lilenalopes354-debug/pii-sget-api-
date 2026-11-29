package br.com.sget.api;

import br.com.sget.api.model.Colaborador;
import br.com.sget.api.model.Equipe;
import br.com.sget.api.repository.ColaboradorRepository;
import br.com.sget.api.repository.EquipeRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN")
class ApiEndpointsIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipeRepository equipeRepository;

    @Autowired
    private ColaboradorRepository colaboradorRepository;

    @Test
    void healthEndpointReturnsOperationalStatus() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.message").value("API SGET funcionando"));
    }

    @Test
    void collaboratorCanBeCreatedListedUpdatedAndDeleted() throws Exception {
        String unique = UUID.randomUUID().toString();
        String createdResponse = mockMvc.perform(post("/api/colaboradores")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Colaborador %s",
                                  "email": "%s@sget.test",
                                  "telefone": "11999999999"
                                }
                                """.formatted(unique, unique)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Colaborador " + unique))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long id = objectMapper.readTree(createdResponse).get("id").asLong();

        mockMvc.perform(get("/api/colaboradores"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/colaboradores/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(unique + "@sget.test"));

        mockMvc.perform(put("/api/colaboradores/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Atualizado %s",
                                  "email": "%s@sget.test",
                                  "telefone": "11888888888"
                                }
                                """.formatted(unique, unique)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Atualizado " + unique));

        mockMvc.perform(delete("/api/colaboradores/{id}", id).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/colaboradores/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void scheduleCanBeCreatedFilteredUpdatedAndDeleted() throws Exception {
        String unique = UUID.randomUUID().toString();
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe " + unique);
        equipe.setDescricao("Equipe de teste de integração");
        equipe = equipeRepository.saveAndFlush(equipe);

        Colaborador colaborador = new Colaborador();
        colaborador.setNome("Colaborador " + unique);
        colaborador.setEmail(unique + "@sget.test");
        colaborador = colaboradorRepository.saveAndFlush(colaborador);

        LocalDate data = LocalDate.now().plusDays(1);
        String createdResponse = mockMvc.perform(post("/api/escalas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(scheduleRequest(
                                "Plantão " + unique, data, equipe.getId(), colaborador.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Plantão " + unique))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long id = objectMapper.readTree(createdResponse).get("id").asLong();
        String isoDate = data.toString();

        mockMvc.perform(get("/api/escalas"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/escalas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipe.id").value(equipe.getId()));

        assertSchedulePresent("/api/escalas/periodo?inicio=%s&fim=%s"
                .formatted(isoDate, isoDate), id);
        assertSchedulePresent("/api/escalas/equipe/%d".formatted(equipe.getId()), id);
        assertSchedulePresent(
                "/api/escalas/colaborador/%d".formatted(colaborador.getId()), id);

        mockMvc.perform(put("/api/escalas/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(scheduleRequest(
                                "Plantão atualizado " + unique,
                                data.plusDays(1),
                                equipe.getId(),
                                colaborador.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Plantão atualizado " + unique));

        mockMvc.perform(delete("/api/escalas/{id}", id).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/escalas/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void scheduleRejectsEndTimeBeforeStartTime() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe " + UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        mockMvc.perform(post("/api/escalas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Horário inválido",
                                  "data": "%s",
                                  "horaInicio": "12:00:00",
                                  "horaFim": "11:00:00",
                                  "equipeId": %d,
                                  "colaboradorIds": [],
                                  "tipoRecorrencia": "PONTUAL"
                                }
                                """.formatted(LocalDate.now().plusDays(1), equipe.getId())))
                .andExpect(status().isBadRequest());
    }

    private void assertSchedulePresent(String endpoint, long expectedId) throws Exception {
        MvcResult result = mockMvc.perform(get(endpoint))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode schedules = objectMapper.readTree(result.getResponse().getContentAsString());
        boolean found = schedules.isArray()
                && StreamSupport.stream(schedules.spliterator(), false)
                        .anyMatch(schedule -> schedule.path("id").asLong() == expectedId);
        assertTrue(found, "Expected schedule " + expectedId + " in " + endpoint);
    }

    private String scheduleRequest(String name, LocalDate date, long teamId, long collaboratorId) {
        return """
                {
                  "nome": "%s",
                  "data": "%s",
                  "horaInicio": "08:00:00",
                  "horaFim": "12:00:00",
                  "observacoes": "Teste de integração",
                  "equipeId": %d,
                  "colaboradorIds": [%d],
                  "tipoRecorrencia": "PONTUAL"
                }
                """.formatted(name, date, teamId, collaboratorId);
    }
}
