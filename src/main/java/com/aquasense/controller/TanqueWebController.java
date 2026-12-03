package com.aquasense.controller;

import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import com.aquasense.service.TanqueMonitorService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Cadastro de tanques (localização, dono e nó LoRa).
 */
@Controller
@RequestMapping("/tanques")
public class TanqueWebController {

    private final TanqueRepository tanqueRepository;
    private final UsuarioRepository usuarioRepository;
    private final TanqueMonitorService monitorService;

    public TanqueWebController(
            TanqueRepository tanqueRepository,
            UsuarioRepository usuarioRepository,
            TanqueMonitorService monitorService) {
        this.tanqueRepository = tanqueRepository;
        this.usuarioRepository = usuarioRepository;
        this.monitorService = monitorService;
    }

    @GetMapping
    public String listar(Authentication auth, Model model) {
        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        List<Tanque> tanques;

        if ("ADMIN".equals(logado.getRole())) {
            tanques = tanqueRepository.findAll();
        } else {
            tanques = tanqueRepository.findByUsuarioIdOrderByNomeAsc(logado.getId());
        }

        // Status para a listagem
        model.addAttribute("tanques", tanques.stream().map(monitorService::montar).toList());
        model.addAttribute("logado", logado);
        return "tanques";
    }

    @GetMapping("/novo")
    public String novo(
            @RequestParam(required = false) Long piscicultorId,
            Authentication auth,
            Model model) {

        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Tanque tanque = new Tanque();
        tanque.setPais("Brasil");
        tanque.setAtivo(true);

        if ("PISCICULTOR".equals(logado.getRole())) {
            tanque.setUsuario(logado);
        } else if (piscicultorId != null) {
            tanque.setUsuario(usuarioRepository.findById(piscicultorId).orElse(null));
        }

        model.addAttribute("tanque", tanque);
        model.addAttribute("editando", false);
        if ("ADMIN".equals(logado.getRole())) {
            model.addAttribute("piscicultores",
                    usuarioRepository.findByRoleAndAtivoTrueOrderByNomeCompletoAsc("PISCICULTOR"));
        }
        model.addAttribute("logado", logado);
        return "tanque-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Authentication auth, Model model) {
        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Tanque tanque = tanqueRepository.findById(id).orElseThrow();

        if (!monitorService.podeVer(tanque, logado)) {
            return "redirect:/tanques";
        }

        model.addAttribute("tanque", tanque);
        model.addAttribute("editando", true);
        if ("ADMIN".equals(logado.getRole())) {
            model.addAttribute("piscicultores",
                    usuarioRepository.findByRoleAndAtivoTrueOrderByNomeCompletoAsc("PISCICULTOR"));
        }
        model.addAttribute("logado", logado);
        return "tanque-form";
    }

    @PostMapping
    public String salvar(
            @ModelAttribute Tanque form,
            @RequestParam(required = false) Long piscicultorId,
            Authentication auth,
            RedirectAttributes redirect) {

        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Tanque salvo;

        if (form.getId() != null) {
            salvo = tanqueRepository.findById(form.getId()).orElse(null);
            if (salvo == null || !monitorService.podeVer(salvo, logado)) {
                redirect.addFlashAttribute("erro", "Você não pode editar este viveiro.");
                return "redirect:/tanques";
            }
        } else {
            salvo = new Tanque();
        }

        salvo.setNome(form.getNome());
        salvo.setCodigoNo(form.getCodigoNo());
        salvo.setDescricao(form.getDescricao());
        salvo.setEndereco(form.getEndereco());
        salvo.setCidade(form.getCidade());
        salvo.setEstado(form.getEstado());
        salvo.setPais(form.getPais() != null ? form.getPais() : "Brasil");
        salvo.setLatitude(form.getLatitude());
        salvo.setLongitude(form.getLongitude());
        salvo.setAreaM2(form.getAreaM2());
        salvo.setEspecie(form.getEspecie());
        salvo.setAtivo(form.isAtivo());

        // Piscicultor: sempre dono. Admin: só altera dono se escolher alguém.
        if ("PISCICULTOR".equals(logado.getRole())) {
            salvo.setUsuario(logado);
        } else if (piscicultorId != null) {
            Usuario dono = usuarioRepository.findById(piscicultorId).orElse(null);
            if (dono != null && "PISCICULTOR".equalsIgnoreCase(dono.getRole())) {
                salvo.setUsuario(dono);
            }
        }

        try {
            tanqueRepository.save(salvo);
        } catch (Exception e) {
            redirect.addFlashAttribute("erro",
                    "Não foi possível salvar. Verifique se o código do sensor já não está em outro viveiro.");
            if (form.getId() != null) {
                return "redirect:/tanques/editar/" + form.getId();
            }
            return "redirect:/tanques/novo";
        }
        redirect.addFlashAttribute("mensagem",
                "Viveiro salvo. Com latitude e longitude, ele aparece no mapa.");
        return "redirect:/tanques";
    }

    @GetMapping("/desativar/{id}")
    public String desativar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Usuario logado = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Tanque t = tanqueRepository.findById(id).orElseThrow();
        if (!monitorService.podeVer(t, logado)) {
            return "redirect:/tanques";
        }
        t.setAtivo(false);
        tanqueRepository.save(t);
        redirect.addFlashAttribute("mensagem", "Tanque desativado.");
        return "redirect:/tanques";
    }
}
