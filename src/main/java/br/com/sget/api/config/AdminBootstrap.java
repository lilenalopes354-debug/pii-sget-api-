package br.com.sget.api.config;

import br.com.sget.api.model.PerfilUsuario;
import br.com.sget.api.model.Usuario;
import br.com.sget.api.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {

    private static final Logger logger = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    ApplicationRunner createInitialAdmin(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String password,
            @Value("${app.admin.name:Administrador SGET}") String name) {
        return args -> {
            if (email.isBlank() && password.isBlank()) {
                logger.warn("Nenhum administrador inicial criado. Configure SGET_ADMIN_EMAIL e SGET_ADMIN_PASSWORD.");
                return;
            }
            if (email.isBlank() || password.isBlank()) {
                throw new IllegalStateException("SGET_ADMIN_EMAIL e SGET_ADMIN_PASSWORD devem ser configurados juntos");
            }
            if (password.length() < 12 || password.length() > 72) {
                throw new IllegalStateException("SGET_ADMIN_PASSWORD deve ter entre 12 e 72 caracteres");
            }

            String normalizedEmail = email.trim().toLowerCase();
            if (!usuarioRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                usuarioRepository.save(new Usuario(name, normalizedEmail,
                        passwordEncoder.encode(password), PerfilUsuario.ADMIN));
                logger.info("Administrador inicial criado para {}", normalizedEmail);
            }
        };
    }
}
