package com.aquasense.controller;

import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * CRUD de piscicultores (admin).
 */
@Controller
@RequestMapping("/piscicultores")
public class PiscicultorController {

    private final UsuarioRepository usuarioRepository;
    private final TanqueRepository tanqueRepository;
    private final PasswordEncoder encoder;
    private final String senhaInicial;

    public PiscicultorController(
            UsuarioRepository usuarioRepository,
            TanqueRepository tanqueRepository,
            PasswordEncoder encoder,
            @Value("${aquasense.piscicultor.senha-inicial:}") String senhaInicial) {
        this.usuarioRepository = usuarioRepository;
        this.tanqueRepository = tanqueRepository;
        this.encoder = encoder;
        this.senhaInicial = senhaInicial;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("piscicultores",
                usuarioRepository.findByRoleOrderByNomeCompletoAsc("PISCICULTOR"));
        return "piscicultores";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        Usuario novo = new Usuario();
        novo.setRole("PISCICULTOR");
        novo.setPais("Brasil");
        novo.setAtivo(true);
        model.addAttribute("piscicultor", novo);
        model.addAttribute("editando", false);
        return "piscicultor-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Usuario u = usuarioRepository.findById(id).orElseThrow();
        if (!"PISCICULTOR".equalsIgnoreCase(u.getRole())) {
            redirect.addFlashAttribute("erro", "Este cadastro não é de piscicultor.");
            return "redirect:/piscicultores";
        }
        model.addAttribute("piscicultor", u);
        model.addAttribute("editando", true);
        model.addAttribute("qtdTanques", tanqueRepository.countByUsuarioId(id));
        return "piscicultor-form";
    }

    @GetMapping("/ver/{id}")
    public String ver(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Usuario u = usuarioRepository.findById(id).orElseThrow();
        if (!"PISCICULTOR".equalsIgnoreCase(u.getRole())) {
            redirect.addFlashAttribute("erro", "Este cadastro não é de piscicultor.");
            return "redirect:/piscicultores";
        }
        model.addAttribute("piscicultor", u);
        model.addAttribute("tanques", tanqueRepository.findByUsuarioIdOrderByNomeAsc(id));
        return "piscicultor-detalhe";
    }

    @PostMapping
    public String salvar(
            @ModelAttribute("piscicultor") Usuario form,
            @RequestParam(required = false) String novaSenha,
            RedirectAttributes redirect) {

        Usuario salvo;
        if (form.getId() != null) {
            salvo = usuarioRepository.findById(form.getId()).orElseThrow();
            // Só atualiza a senha se uma nova for informada
            if (novaSenha != null && !novaSenha.isBlank()) {
                salvo.setPassword(encoder.encode(novaSenha));
            }
        } else {
            salvo = new Usuario();
            String configurada = senhaInicial == null ? "" : senhaInicial.trim();
            String senha = novaSenha != null && !novaSenha.isBlank()
                    ? novaSenha.trim()
                    : configurada;
            if (senha.isBlank()) {
                redirect.addFlashAttribute("erro",
                        "Informe a senha inicial. Não há senha configurada no ambiente.");
                return "redirect:/piscicultores/novo";
            }
            salvo.setPassword(encoder.encode(senha));
        }

        salvo.setUsername(form.getUsername());
        salvo.setRole("PISCICULTOR");
        salvo.setNomeCompleto(form.getNomeCompleto());
        salvo.setEmail(form.getEmail());
        salvo.setTelefone(form.getTelefone());
        salvo.setDocumento(form.getDocumento());
        salvo.setPropriedade(form.getPropriedade());
        salvo.setCidade(form.getCidade());
        salvo.setEstado(form.getEstado());
        salvo.setPais(form.getPais() != null ? form.getPais() : "Brasil");
        salvo.setObservacoes(form.getObservacoes());
        salvo.setAtivo(form.isAtivo());

        usuarioRepository.save(salvo);
        redirect.addFlashAttribute("mensagem", "Piscicultor salvo.");
        return "redirect:/piscicultores";
    }

    @GetMapping("/desativar/{id}")
    public String desativar(@PathVariable Long id, RedirectAttributes redirect) {
        Usuario u = usuarioRepository.findById(id).orElseThrow();
        if (!"PISCICULTOR".equalsIgnoreCase(u.getRole())) {
            redirect.addFlashAttribute("erro", "Só é possível desativar piscicultores por aqui.");
            return "redirect:/piscicultores";
        }
        u.setAtivo(false);
        usuarioRepository.save(u);
        redirect.addFlashAttribute("mensagem",
                "Piscicultor desativado. Os viveiros dele continuam no histórico.");
        return "redirect:/piscicultores";
    }
}
