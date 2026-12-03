package com.aquasense.controller;

import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.service.AcessoLeituraService;
import com.aquasense.service.AcessoLeituraService.ScopedNode;
import com.aquasense.service.LeituraQueryService;
import com.aquasense.service.PrevisaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * API de leituras. Piscicultor so ve dados dos proprios sensores.
 */
@RestController
@RequestMapping("/dados")
public class SensorController {

    private final LeituraQueryService queryService;
    private final PrevisaoService previsaoService;
    private final AcessoLeituraService acessoLeituraService;

    public SensorController(
            LeituraQueryService queryService,
            PrevisaoService previsaoService,
            AcessoLeituraService acessoLeituraService) {
        this.queryService = queryService;
        this.previsaoService = previsaoService;
        this.acessoLeituraService = acessoLeituraService;
    }

    @GetMapping("/recentes")
    public List<LeituraResponseDTO> recentes(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Collections.emptyList();
        }
        return queryService.historico(escopo.nodeId());
    }

    @GetMapping("/ultima")
    public ResponseEntity<LeituraResponseDTO> ultima(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return ResponseEntity.noContent().build();
        }
        return queryService.ultima(escopo.nodeId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/historico")
    public List<LeituraResponseDTO> historico(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId,
            @RequestParam(required = false) Long de,
            @RequestParam(required = false) Long ate) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Collections.emptyList();
        }
        if (de != null && ate != null) {
            return queryService.historicoPeriodo(escopo.nodeId(), de, ate);
        }
        return queryService.historico(escopo.nodeId());
    }

    @GetMapping("/media-hoje")
    public Map<String, Double> mediaHoje(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Map.of("media", 0.0);
        }
        Double media = queryService.mediaHoje(escopo.nodeId());
        return Map.of("media", media != null ? media : 0.0);
    }

    @GetMapping("/tendencia")
    public Map<String, String> tendencia(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Map.of("tendencia", "SEM DADOS");
        }
        return Map.of("tendencia", queryService.calcularTendencia(escopo.nodeId()));
    }

    @GetMapping("/previsao")
    public Map<String, Object> previsao(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Map.of("previsao", 0.0);
        }
        Double p = previsaoService.preverTemperatura(escopo.nodeId());
        return Map.of("previsao", p != null ? p : 0.0);
    }

    @GetMapping("/previsao-risco")
    public Map<String, String> previsaoRisco(
            Authentication auth,
            @RequestParam(required = false) Long tanqueId,
            @RequestParam(required = false) String nodeId) {
        ScopedNode escopo = acessoLeituraService.resolver(auth, tanqueId, nodeId);
        if (escopo.semDados()) {
            return Map.of("risco", "SEM DADOS");
        }
        return Map.of("risco", previsaoService.preverRiscoTemperatura(escopo.nodeId()));
    }
}
