package com.aquasense.controller;

import com.aquasense.service.RelatorioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/relatorio")
public class RelatorioController {

    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> gerar(
            @RequestParam(required = false) String de,
            @RequestParam(required = false) String ate,
            @RequestParam(required = false) String nodeId,
            @RequestParam(required = false) String tanque) {

        long[] periodo = ExportacaoController.resolverPeriodo(de, ate);
        String rotulo = (tanque != null && !tanque.isBlank())
                ? tanque
                : (nodeId != null && !nodeId.isBlank() ? "Nó " + nodeId : "Todos os tanques");
        byte[] pdf = service.gerarPdf(periodo[0], periodo[1], nodeId, rotulo);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=aquasense-relatorio.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
