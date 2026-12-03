package com.aquasense.controller;

import com.aquasense.dto.TanqueMapaDTO;
import com.aquasense.model.Usuario;
import com.aquasense.repository.UsuarioRepository;
import com.aquasense.service.TanqueMonitorService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Mapa dos tanques. Admin vê todos; piscicultor só os próprios.
 */
@Controller
public class MapaController {

    private final TanqueMonitorService monitorService;
    private final UsuarioRepository usuarioRepository;

    public MapaController(TanqueMonitorService monitorService, UsuarioRepository usuarioRepository) {
        this.monitorService = monitorService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/mapa")
    public String mapa(Authentication auth, Model model) {
        Usuario u = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        model.addAttribute("usuario", u);
        return "mapa";
    }

    @GetMapping("/api/mapa/tanques")
    @ResponseBody
    public List<TanqueMapaDTO> marcadores(Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        return monitorService.listarParaMapa(u);
    }

    @GetMapping("/api/mapa/tanques/{id}")
    @ResponseBody
    public ResponseEntity<TanqueMapaDTO> detalhe(@PathVariable Long id, Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        return monitorService.detalhe(id, u)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
