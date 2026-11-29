package br.com.sget.api.service;

import br.com.sget.api.model.TokenRecuperacaoSenha;
import br.com.sget.api.model.Usuario;
import br.com.sget.api.repository.TokenRecuperacaoSenhaRepository;
import br.com.sget.api.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class RecuperacaoSenhaService {

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final String uiBaseUrl;
    private final String mailHost;
    private final String mailFrom;
    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperacaoSenhaService(
            UsuarioRepository usuarioRepository,
            TokenRecuperacaoSenhaRepository tokenRepository,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder,
            @Value("${app.ui.base-url}") String uiBaseUrl,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from}") String mailFrom) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.uiBaseUrl = uiBaseUrl;
        this.mailHost = mailHost;
        this.mailFrom = mailFrom;
    }

    @Transactional
    public void solicitar(String email) {
        if (mailHost.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Recuperação de senha indisponível: SMTP não configurado");
        }

        usuarioRepository.findByEmailIgnoreCase(email.trim())
                .filter(Usuario::isAtivo)
                .ifPresent(usuario -> enviarToken(usuario));
    }

    @Transactional
    public void redefinir(String token, String novaSenha) {
        TokenRecuperacaoSenha recuperacao = tokenRepository
                .findByTokenHashAndUsadoFalseAndExpiraEmAfter(hash(token), Instant.now())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Token de recuperação inválido ou expirado"));
        recuperacao.marcarUsado();
        recuperacao.getUsuario().alterarSenha(passwordEncoder.encode(novaSenha));
        tokenRepository.save(recuperacao);
        usuarioRepository.save(recuperacao.getUsuario());
    }

    private void enviarToken(Usuario usuario) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.deleteAllByUsuarioId(usuario.getId());
        tokenRepository.save(new TokenRecuperacaoSenha(usuario, hash(token),
                Instant.now().plus(30, ChronoUnit.MINUTES)));

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(usuario.getEmail());
        message.setSubject("Redefinição de senha - SGET");
        message.setText("Use o link para redefinir sua senha: "
                + uiBaseUrl + "/redefinir-senha?token=" + token
                + "\nO link expira em 30 minutos.");
        mailSender.send(message);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível", exception);
        }
    }
}
