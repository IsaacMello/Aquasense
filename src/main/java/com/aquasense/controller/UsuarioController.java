package com.aquasense.controller;

import com.aquasense.model.Usuario;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/**
 * Cadastro de usuários de sistema (administradores).
 * Piscicultores ficam em {@link PiscicultorController}.
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private static final Set<String> ROLES_SISTEMA = Set.of("ADMIN");

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public UsuarioController(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", repo.findAll().stream()
                .filter(u -> ROLES_SISTEMA.contains(u.getRole()))
                .sorted((a, b) -> {
                    String na = a.getNomeCompleto() != null ? a.getNomeCompleto() : a.getUsername();
                    String nb = b.getNomeCompleto() != null ? b.getNomeCompleto() : b.getUsername();
                    return na.compareToIgnoreCase(nb);
                })
                .toList());
        return "usuarios";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        Usuario u = new Usuario();
        u.setRole("ADMIN");
        u.setAtivo(true);
        model.addAttribute("usuario", u);
        model.addAttribute("editando", false);
        return "usuario-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Usuario u = repo.findById(id).orElseThrow();
        if (!ROLES_SISTEMA.contains(u.getRole())) {
            redirect.addFlashAttribute("erro", "Este usuário é piscicultor. Edite em Piscicultores.");
            return "redirect:/usuarios";
        }
        model.addAttribute("usuario", u);
        model.addAttribute("editando", true);
        return "usuario-form";
    }

    @PostMapping
    public String salvar(
            @ModelAttribute("usuario") Usuario form,
            @RequestParam(required = false) String novaSenha,
            Authentication auth,
            RedirectAttributes redirect) {

        String role = form.getRole();
        if (role == null || !ROLES_SISTEMA.contains(role)) {
            redirect.addFlashAttribute("erro", "Perfil inválido. Use Administrador.");
            return "redirect:/usuarios";
        }

        String username = form.getUsername() != null ? form.getUsername().trim() : "";
        if (username.isBlank()) {
            redirect.addFlashAttribute("erro", "Informe o usuário de acesso.");
            return "redirect:/usuarios/novo";
        }

        Usuario salvo;
        if (form.getId() != null) {
            salvo = repo.findById(form.getId()).orElseThrow();
            if (!ROLES_SISTEMA.contains(salvo.getRole())) {
                redirect.addFlashAttribute("erro", "Não é possível editar piscicultor por aqui.");
                return "redirect:/usuarios";
            }

            // Não deixar o admin logado se desativar
            if (auth != null && auth.getName().equals(salvo.getUsername()) && !form.isAtivo()) {
                redirect.addFlashAttribute("erro", "Você não pode desativar a própria conta.");
                return "redirect:/usuarios/editar/" + salvo.getId();
            }

            // Não remover o último admin ativo
            if ("ADMIN".equals(salvo.getRole()) && !"ADMIN".equals(role)) {
                long outrosAdmins = repo.findAll().stream()
                        .filter(u -> "ADMIN".equals(u.getRole()) && u.isAtivo())
                        .filter(u -> !u.getId().equals(salvo.getId()))
                        .count();
                if (outrosAdmins == 0) {
                    redirect.addFlashAttribute("erro", "Precisa existir pelo menos um administrador ativo.");
                    return "redirect:/usuarios/editar/" + salvo.getId();
                }
            }

            if (novaSenha != null && !novaSenha.isBlank()) {
                salvo.setPassword(encoder.encode(novaSenha));
            }
        } else {
            if (repo.findByUsername(username).isPresent()) {
                redirect.addFlashAttribute("erro", "Já existe um usuário com esse login.");
                return "redirect:/usuarios/novo";
            }
            if (novaSenha == null || novaSenha.isBlank()) {
                redirect.addFlashAttribute("erro", "Informe a senha inicial.");
                return "redirect:/usuarios/novo";
            }
            salvo = new Usuario();
            salvo.setPassword(encoder.encode(novaSenha));
        }

        // Username único ao editar
        if (form.getId() != null) {
            var outro = repo.findByUsername(username);
            if (outro.isPresent() && !outro.get().getId().equals(salvo.getId())) {
                redirect.addFlashAttribute("erro", "Já existe um usuário com esse login.");
                return "redirect:/usuarios/editar/" + salvo.getId();
            }
        }

        salvo.setUsername(username);
        salvo.setRole(role);
        salvo.setNomeCompleto(trimOrNull(form.getNomeCompleto()));
        salvo.setEmail(trimOrNull(form.getEmail()));
        salvo.setTelefone(trimOrNull(form.getTelefone()));
        salvo.setAtivo(form.isAtivo());

        repo.save(salvo);
        redirect.addFlashAttribute("mensagem", "Usuário salvo.");
        return "redirect:/usuarios";
    }

    @GetMapping("/desativar/{id}")
    public String desativar(
            @PathVariable Long id,
            Authentication auth,
            RedirectAttributes redirect) {
        Usuario u = repo.findById(id).orElseThrow();
        if (!ROLES_SISTEMA.contains(u.getRole())) {
            return "redirect:/usuarios";
        }
        if (auth != null && auth.getName().equals(u.getUsername())) {
            redirect.addFlashAttribute("erro", "Você não pode desativar a própria conta.");
            return "redirect:/usuarios";
        }
        if ("ADMIN".equals(u.getRole())) {
            long outros = repo.findAll().stream()
                    .filter(x -> "ADMIN".equals(x.getRole()) && x.isAtivo())
                    .filter(x -> !x.getId().equals(id))
                    .count();
            if (outros == 0) {
                redirect.addFlashAttribute("erro", "Não é possível desativar o único administrador.");
                return "redirect:/usuarios";
            }
        }
        u.setAtivo(false);
        repo.save(u);
        redirect.addFlashAttribute("mensagem", "Usuário desativado.");
        return "redirect:/usuarios";
    }

    @GetMapping("/deletar/{id}")
    public String deletar(
            @PathVariable Long id,
            Authentication auth,
            RedirectAttributes redirect) {
        Usuario u = repo.findById(id).orElseThrow();
        if (!ROLES_SISTEMA.contains(u.getRole())) {
            return "redirect:/usuarios";
        }
        if (auth != null && auth.getName().equals(u.getUsername())) {
            redirect.addFlashAttribute("erro", "Você não pode excluir a própria conta.");
            return "redirect:/usuarios";
        }
        if ("ADMIN".equals(u.getRole())) {
            long outros = repo.findAll().stream()
                    .filter(x -> "ADMIN".equals(x.getRole()) && x.isAtivo())
                    .filter(x -> !x.getId().equals(id))
                    .count();
            if (outros == 0) {
                redirect.addFlashAttribute("erro", "Não é possível excluir o único administrador.");
                return "redirect:/usuarios";
            }
        }
        repo.deleteById(id);
        redirect.addFlashAttribute("mensagem", "Usuário removido.");
        return "redirect:/usuarios";
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
