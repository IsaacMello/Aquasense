package com.aquasense.controller;

import com.aquasense.model.Usuario;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Conta do usuário logado: nome, contato e troca de senha.
 */
@Controller
@RequestMapping("/conta")
public class ContaController {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public ContaController(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @GetMapping
    public String form(Authentication auth, Model model) {
        Usuario u = repo.findByUsername(auth.getName()).orElseThrow();
        model.addAttribute("usuario", u);
        return "conta";
    }

    @PostMapping
    public String salvar(
            Authentication auth,
            @RequestParam String nomeCompleto,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String telefone,
            @RequestParam(required = false) String senhaAtual,
            @RequestParam(required = false) String novaSenha,
            @RequestParam(required = false) String confirmarSenha,
            RedirectAttributes redirect) {

        Usuario u = repo.findByUsername(auth.getName()).orElseThrow();

        u.setNomeCompleto(nomeCompleto != null && !nomeCompleto.isBlank() ? nomeCompleto.trim() : null);
        u.setEmail(email != null && !email.isBlank() ? email.trim() : null);
        u.setTelefone(telefone != null && !telefone.isBlank() ? telefone.trim() : null);

        boolean querTrocarSenha = novaSenha != null && !novaSenha.isBlank();
        if (querTrocarSenha) {
            if (senhaAtual == null || senhaAtual.isBlank()
                    || !encoder.matches(senhaAtual, u.getPassword())) {
                redirect.addFlashAttribute("erro", "Senha atual incorreta.");
                return "redirect:/conta";
            }
            if (!novaSenha.equals(confirmarSenha)) {
                redirect.addFlashAttribute("erro", "A confirmação da nova senha não confere.");
                return "redirect:/conta";
            }
            if (novaSenha.length() < 4) {
                redirect.addFlashAttribute("erro", "A nova senha precisa ter pelo menos 4 caracteres.");
                return "redirect:/conta";
            }
            u.setPassword(encoder.encode(novaSenha));
        }

        repo.save(u);
        redirect.addFlashAttribute("mensagem",
                querTrocarSenha ? "Dados e senha atualizados." : "Dados atualizados.");
        return "redirect:/conta";
    }
}
