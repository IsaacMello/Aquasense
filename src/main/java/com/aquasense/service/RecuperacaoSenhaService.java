package com.aquasense.service;

import com.aquasense.model.PasswordResetToken;
import com.aquasense.model.Usuario;
import com.aquasense.repository.PasswordResetTokenRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Fluxo de recuperação de senha.
 */
@Service
public class RecuperacaoSenhaService {

    private static final int VALIDADE_HORAS = 1;

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public RecuperacaoSenhaService(
            UsuarioRepository usuarioRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    /**
     * Resposta genérica ao usuário para não revelar se a conta existe.
     */
    @Transactional
    public void solicitarRecuperacao(String usuarioOuEmail, String baseUrl) {
        if (usuarioOuEmail == null || usuarioOuEmail.isBlank()) {
            return;
        }

        String busca = usuarioOuEmail.trim();
        Optional<Usuario> opt = usuarioRepository.findByUsername(busca);
        if (opt.isEmpty()) {
            opt = usuarioRepository.findByEmailIgnoreCase(busca);
        }

        if (opt.isEmpty() || !opt.get().isAtivo()) {
            return;
        }

        Usuario usuario = opt.get();
        if (usuario.getEmail() == null || usuario.getEmail().isBlank()) {
            // Sem e-mail cadastrado
            return;
        }

        PasswordResetToken reset = new PasswordResetToken();
        reset.setToken(UUID.randomUUID().toString().replace("-", ""));
        reset.setUsuario(usuario);
        reset.setExpiresAt(LocalDateTime.now().plusHours(VALIDADE_HORAS));
        reset.setUsado(false);
        tokenRepository.save(reset);

        String link = baseUrl + "/redefinir-senha?token=" + reset.getToken();
        emailService.enviarRecuperacaoSenha(
                usuario.getEmail(),
                usuario.getNomeCompleto() != null ? usuario.getNomeCompleto() : usuario.getUsername(),
                link);
    }

    public Optional<PasswordResetToken> validarToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return tokenRepository.findByTokenAndUsadoFalse(token.trim())
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Transactional
    public boolean redefinirSenha(String token, String novaSenha) {
        Optional<PasswordResetToken> opt = validarToken(token);
        if (opt.isEmpty()) {
            return false;
        }
        if (novaSenha == null || novaSenha.length() < 4) {
            return false;
        }

        PasswordResetToken reset = opt.get();
        Usuario usuario = reset.getUsuario();
        usuario.setPassword(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);

        reset.setUsado(true);
        tokenRepository.save(reset);
        return true;
    }
}
