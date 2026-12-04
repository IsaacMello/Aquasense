package com.aquasense.controller;

import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;

/**
 * Página de exportações (PDF, CSV, Excel).
 */
@Controller
public class ExportacoesController {

    private final TanqueRepository tanqueRepository;
    private final UsuarioRepository usuarioRepository;

    public ExportacoesController(TanqueRepository tanqueRepository,
                                 UsuarioRepository usuarioRepository) {
        this.tanqueRepository = tanqueRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/exportacoes")
    public String pagina(Authentication auth, Model model) {
        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        List<Tanque> tanques;
        if (logado != null && "ADMIN".equalsIgnoreCase(logado.getRole())) {
            tanques = tanqueRepository.findByAtivoTrueOrderByNomeAsc();
        } else if (logado != null) {
            tanques = tanqueRepository.findByUsuarioIdOrderByNomeAsc(logado.getId());
        } else {
            tanques = List.of();
        }
        LocalDate hoje = LocalDate.now();
        model.addAttribute("tanques", tanques);
        model.addAttribute("de", hoje.minusDays(7).toString());
        model.addAttribute("ate", hoje.toString());
        return "exportacoes";
    }
}
