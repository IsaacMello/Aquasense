package com.aquasense.service;

/**
 * Envio de e-mail. Implementação atual só registra no log; SMTP fica para depois.
 */
public interface EmailService {

    void enviarRecuperacaoSenha(String emailDestino, String nome, String linkReset);
}
