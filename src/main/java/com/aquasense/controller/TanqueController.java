package com.aquasense.controller;

import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API de tanques para o dashboard (seletor).
 * Cadastro web em {@link TanqueWebController}.
 */
@RestController
@RequestMapping("/api/tanques")
public class TanqueController {

    private final TanqueRepository tanqueRepo;
    private final UsuarioRepository userRepo;

    public TanqueController(TanqueRepository tanqueRepo, UsuarioRepository userRepo) {
        this.tanqueRepo = tanqueRepo;
        this.userRepo = userRepo;
    }

    @GetMapping
    public List<Tanque> listar(Authentication auth) {
        Usuario user = userRepo.findByUsername(auth.getName()).orElseThrow();
        if ("ADMIN".equals(user.getRole())) {
            return tanqueRepo.findByAtivoTrueOrderByNomeAsc();
        }
        return tanqueRepo.findByUsuario(user);
    }
}
