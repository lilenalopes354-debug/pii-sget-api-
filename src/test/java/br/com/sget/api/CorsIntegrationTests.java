package br.com.sget.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CorsIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void vercelFrontendOriginIsAllowedForCredentialedApiRequests() throws Exception {
        mockMvc.perform(options("/api/auth/csrf")
                        .header("Origin", "https://sget-ui.vercel.app")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "x-xsrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin",
                        "https://sget-ui.vercel.app"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Headers",
                        org.hamcrest.Matchers.containsStringIgnoringCase("x-xsrf-token")));
    }

    @Test
    void sgetVercelPreviewOriginIsAllowedForApiRequests() throws Exception {
        mockMvc.perform(options("/api/equipes")
                        .header("Origin",
                                "https://sget-ui-git-main-lilenalopes354-debug-projects.vercel.app")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-xsrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin",
                        "https://sget-ui-git-main-lilenalopes354-debug-projects.vercel.app"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void unrelatedVercelPreviewOriginIsNotAllowed() throws Exception {
        mockMvc.perform(options("/api/equipes")
                        .header("Origin",
                                "https://other-ui-git-main-lilenalopes354-debug-projects.vercel.app")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void unknownOriginIsNotAllowed() throws Exception {
        mockMvc.perform(options("/api/auth/csrf")
                        .header("Origin", "https://unexpected.invalid")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
