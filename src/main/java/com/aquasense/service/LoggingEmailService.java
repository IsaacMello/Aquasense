package com.aquasense.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Stub de e-mail: grava o link no log (útil sem SMTP).
 * Trocar por implementação real quando houver provedor.
 */
@Service
public class LoggingEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailService.class);

    @Override
    public void enviarRecuperacaoSenha(String emailDestino, String nome, String linkReset) {
        log.info("""
                ========== RECUPERAÇÃO DE SENHA (SMTP não configurado) ==========
                Para: {}
                Nome: {}
                Link (válido por 1 hora):
                {}
                =================================================================
                """, emailDestino, nome != null ? nome : "(sem nome)", linkReset);
    }
}
