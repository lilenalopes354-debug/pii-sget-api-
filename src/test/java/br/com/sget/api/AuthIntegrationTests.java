package br.com.sget.api;

import br.com.sget.api.model.PerfilUsuario;
import br.com.sget.api.model.Equipe;
import br.com.sget.api.model.Escala;
import br.com.sget.api.model.Usuario;
import br.com.sget.api.repository.EquipeRepository;
import br.com.sget.api.repository.EscalaRepository;
import br.com.sget.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTests {

    private static final String PASSWORD = "SenhaSegura#2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipeRepository equipeRepository;

    @Autowired
    private EscalaRepository escalaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void criarUsuario() {
        usuarioRepository.save(new Usuario("Usuário de teste",
                "teste-auth@sget.test", passwordEncoder.encode(PASSWORD), PerfilUsuario.USUARIO));
    }

    @Test
    void loginCreatesSessionAndAllowsCurrentUserLookup() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"teste-auth@sget.test","senha":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("teste-auth@sget.test"))
                .andReturn();

        mockMvc.perform(get("/api/auth/me").session((MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("USUARIO"));
    }

    @Test
    void csrfEndpointIssuesReadableCookieForSpa() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())));
    }

    @Test
    void logoutInvalidatesAuthenticatedSession() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"teste-auth@sget.test","senha":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(post("/api/auth/logout")
                        .with(csrf())
                        .session((MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/colaboradores"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCanReadTeamsAndSchedulesWithoutCollaboratorDetails() throws Exception {
        mockMvc.perform(get("/api/equipes"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/escalas"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipes").isNumber())
                .andExpect(jsonPath("$.colaboradores").isNumber());
    }

    @Test
    void anonymousCanCreateTeamWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/equipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Equipe pública de teste","descricao":"Cadastro sem login"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Equipe pública de teste"))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void anonymousCanCreateScheduleWithoutCsrfOrCollaborators() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe escala " + java.util.UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        mockMvc.perform(post("/api/escalas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"Escala pública de teste",
                                  "data":"2026-12-01",
                                  "horaInicio":"09:00:00",
                                  "horaFim":"17:00:00",
                                  "equipeId":%d,
                                  "colaboradorIds":[]
                                }
                                """.formatted(equipe.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Escala pública de teste"))
                .andExpect(jsonPath("$.colaboradores").doesNotExist());
    }

    @Test
    void anonymousCanUpdateTeamWithoutCsrfToken() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe editável " + java.util.UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        mockMvc.perform(put("/api/equipes/{id}", equipe.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Equipe atualizada","descricao":"Descrição atualizada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Equipe atualizada"))
                .andExpect(jsonPath("$.descricao").value("Descrição atualizada"));
    }

    @Test
    void anonymousCanDeleteUnassignedTeamWithoutCsrfToken() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe para excluir " + java.util.UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        mockMvc.perform(delete("/api/equipes/{id}", equipe.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void anonymousCannotDeleteTeamThatHasSchedules() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe vinculada " + java.util.UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        Escala escala = new Escala();
        escala.setNome("Escala vinculada");
        escala.setData(LocalDate.now().plusDays(1));
        escala.setHoraInicio(LocalTime.of(9, 0));
        escala.setHoraFim(LocalTime.of(17, 0));
        escala.setEquipe(equipe);
        escalaRepository.saveAndFlush(escala);

        mockMvc.perform(delete("/api/equipes/{id}", equipe.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void anonymousCanDeleteScheduleWithoutCsrfToken() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe da escala " + java.util.UUID.randomUUID());
        equipe = equipeRepository.saveAndFlush(equipe);

        Escala escala = new Escala();
        escala.setNome("Escala para excluir");
        escala.setData(LocalDate.now().plusDays(1));
        escala.setHoraInicio(LocalTime.of(9, 0));
        escala.setHoraFim(LocalTime.of(17, 0));
        escala.setEquipe(equipe);
        escala = escalaRepository.saveAndFlush(escala);

        mockMvc.perform(delete("/api/escalas/{id}", escala.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void protectedMutationStillRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/colaboradores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Colaborador protegido","email":"protegido@sget.test"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void userRoleCannotAccessAdminUserManagement() throws Exception {
        mockMvc.perform(get("/api/usuarios").with(user("regular").roles("USUARIO")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@sget.test", roles = "ADMIN")
    void administratorCannotDeactivateOwnAccount() throws Exception {
        Usuario admin = usuarioRepository.save(new Usuario("Administrador",
                "admin@sget.test", passwordEncoder.encode(PASSWORD), PerfilUsuario.ADMIN));

        mockMvc.perform(put("/api/usuarios/{id}/status?ativo=false", admin.getId())
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "ator@sget.test", roles = "ADMIN")
    void administratorCannotDeactivateLastActiveAdministrator() throws Exception {
        Usuario admin = usuarioRepository.save(new Usuario("Administrador",
                "admin@sget.test", passwordEncoder.encode(PASSWORD), PerfilUsuario.ADMIN));

        mockMvc.perform(put("/api/usuarios/{id}/status?ativo=false", admin.getId())
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidLoginIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"teste-auth@sget.test","senha":"senha-incorreta"}
                                """))
                .andExpect(status().isUnauthorized());
    }
}
