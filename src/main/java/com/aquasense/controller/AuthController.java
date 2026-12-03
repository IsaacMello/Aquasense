package com.aquasense.controller;

import com.aquasense.service.RecuperacaoSenhaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Login e recuperação de senha.
 */
@Controller
public class AuthController {

    private final RecuperacaoSenhaService recuperacaoSenhaService;

    public AuthController(RecuperacaoSenhaService recuperacaoSenhaService) {
        this.recuperacaoSenhaService = recuperacaoSenhaService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/recuperar-senha")
    public String recuperarForm() {
        return "recuperar-senha";
    }

    @PostMapping("/recuperar-senha")
    public String recuperarSubmit(
            @RequestParam String usuarioOuEmail,
            HttpServletRequest request,
            RedirectAttributes redirect) {

        String baseUrl = request.getScheme() + "://" + request.getServerName()
                + ((request.getServerPort() == 80 || request.getServerPort() == 443)
                ? "" : ":" + request.getServerPort());

        recuperacaoSenhaService.solicitarRecuperacao(usuarioOuEmail, baseUrl);

        redirect.addFlashAttribute("mensagem",
                "Se houver conta com esses dados e e-mail cadastrado, "
                        + "o link de redefinição será enviado. "
                        + "Enquanto o SMTP não estiver configurado, o link também sai no log do servidor.");
        return "redirect:/recuperar-senha?enviado";
    }

    @GetMapping("/redefinir-senha")
    public String redefinirForm(@RequestParam(required = false) String token, Model model) {
        if (token == null || recuperacaoSenhaService.validarToken(token).isEmpty()) {
            model.addAttribute("tokenInvalido", true);
            return "redefinir-senha";
        }
        model.addAttribute("token", token);
        model.addAttribute("tokenInvalido", false);
        return "redefinir-senha";
    }

    @PostMapping("/redefinir-senha")
    public String redefinirSubmit(
            @RequestParam String token,
            @RequestParam String novaSenha,
            @RequestParam String confirmarSenha,
            RedirectAttributes redirect) {

        if (!novaSenha.equals(confirmarSenha)) {
            redirect.addFlashAttribute("erro", "As senhas não coincidem.");
            return "redirect:/redefinir-senha?token=" + token;
        }

        if (novaSenha.length() < 4) {
            redirect.addFlashAttribute("erro", "A senha deve ter pelo menos 4 caracteres.");
            return "redirect:/redefinir-senha?token=" + token;
        }

        boolean ok = recuperacaoSenhaService.redefinirSenha(token, novaSenha);
        if (!ok) {
            redirect.addFlashAttribute("erro",
                    "Link expirado ou já utilizado. Solicite uma nova recuperação.");
            return "redirect:/recuperar-senha";
        }

        redirect.addFlashAttribute("ok", "Senha atualizada. Faça login com a nova senha.");
        return "redirect:/login?recuperada";
    }
}
