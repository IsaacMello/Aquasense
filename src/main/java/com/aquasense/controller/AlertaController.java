package com.aquasense.controller;

import com.aquasense.dto.AlertaViewDTO;
import com.aquasense.service.AcessoLeituraService;
import com.aquasense.service.AlertaHistoricoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaHistoricoService historicoService;
    private final AcessoLeituraService acessoLeituraService;

    public AlertaController(
            AlertaHistoricoService historicoService,
            AcessoLeituraService acessoLeituraService) {
        this.historicoService = historicoService;
        this.acessoLeituraService = acessoLeituraService;
    }

    @GetMapping
    public Map<String, Object> listar(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String nivel,
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) Integer mes) {

        int pagina = Math.max(page, 0);
        int tamanho = size <= 0 ? 20 : Math.min(size, 100);
        Set<String> nos = acessoLeituraService.nosPermitidos(auth);

        Page<AlertaViewDTO> resultado = historicoService.listar(
                tipo, nivel, ano, mes, PageRequest.of(pagina, tamanho), nos);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("content", resultado.getContent());
        out.put("page", resultado.getNumber());
        out.put("size", resultado.getSize());
        out.put("totalElements", resultado.getTotalElements());
        out.put("totalPages", Math.max(1, resultado.getTotalPages()));
        out.put("hasNext", resultado.hasNext() || resultado.getContent().size() >= tamanho);
        return out;
    }

    @GetMapping("/anos")
    public List<Integer> anos(Authentication auth) {
        return historicoService.listarAnos(acessoLeituraService.nosPermitidos(auth));
    }
}
