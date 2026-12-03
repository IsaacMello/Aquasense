package com.aquasense.controller;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.service.ExportacaoService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;

@RestController
@RequestMapping("/export")
public class ExportacaoController {

    private final ExportacaoService service;

    public ExportacaoController(ExportacaoService service) {
        this.service = service;
    }

    @GetMapping("/csv")
    public ResponseEntity<byte[]> csv(
            @RequestParam(required = false) String de,
            @RequestParam(required = false) String ate,
            @RequestParam(required = false) String nodeId) {

        long[] periodo = resolverPeriodo(de, ate);
        byte[] data = service.exportarCsvBytes(periodo[0], periodo[1], nodeId);
        String nome = "aquasense-leituras.csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + nome)
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(data);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> excel(
            @RequestParam(required = false) String de,
            @RequestParam(required = false) String ate,
            @RequestParam(required = false) String nodeId) {

        long[] periodo = resolverPeriodo(de, ate);
        byte[] arquivo = service.exportarExcel(periodo[0], periodo[1], nodeId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=aquasense-leituras.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(arquivo);
    }

    static long[] resolverPeriodo(String de, String ate) {
        var zone = FusoHorarioConfig.BRASIL;
        LocalDate hoje = LocalDate.now(zone);
        LocalDate inicio = de != null && !de.isBlank() ? LocalDate.parse(de) : hoje.minusDays(7);
        LocalDate fim = ate != null && !ate.isBlank() ? LocalDate.parse(ate) : hoje;
        if (fim.isBefore(inicio)) {
            LocalDate tmp = inicio;
            inicio = fim;
            fim = tmp;
        }
        long t0 = inicio.atStartOfDay(zone).toEpochSecond();
        long t1 = fim.plusDays(1).atStartOfDay(zone).toEpochSecond() - 1;
        // proteção: se params inválidos caírem no "agora"
        if (t0 <= 0) {
            t0 = Instant.now().getEpochSecond() - 7L * 24 * 3600;
        }
        if (t1 <= 0) {
            t1 = Instant.now().getEpochSecond();
        }
        return new long[]{t0, t1};
    }
}
