package com.aquasense.controller;

import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Tela inicial com cards de navegação conforme o papel do usuário.
 */
@Controller
public class HomeController {

    private final UsuarioRepository usuarioRepository;
    private final TanqueRepository tanqueRepository;

    public HomeController(UsuarioRepository usuarioRepository, TanqueRepository tanqueRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tanqueRepository = tanqueRepository;
    }

    @GetMapping({"/", "/home"})
    public String home(Authentication auth, Model model) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        model.addAttribute("usuario", usuario);
        model.addAttribute("saudacao", montarSaudacao(usuario));

        if ("ADMIN".equals(usuario.getRole())) {
            model.addAttribute("qtdPiscicultores",
                    usuarioRepository.findByRoleOrderByNomeCompletoAsc("PISCICULTOR").size());
            model.addAttribute("qtdTanques", tanqueRepository.count());
        } else if ("PISCICULTOR".equals(usuario.getRole())) {
            model.addAttribute("qtdTanques", tanqueRepository.countByUsuarioId(usuario.getId()));
        }

        return "home";
    }

    private String montarSaudacao(Usuario u) {
        String nome = u.getNomeCompleto() != null && !u.getNomeCompleto().isBlank()
                ? u.getNomeCompleto().split(" ")[0]
                : u.getUsername();

        int hora = java.time.LocalTime.now().getHour();
        String periodo;
        if (hora < 12) {
            periodo = "Bom dia";
        } else if (hora < 18) {
            periodo = "Boa tarde";
        } else {
            periodo = "Boa noite";
        }
        return periodo + ", " + nome + "!";
    }
}
