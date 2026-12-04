package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.dto.AlertaViewDTO;
import com.aquasense.model.Leitura;
import com.aquasense.repository.LeituraRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Histórico de alertas derivado das leituras (mesmas regras do AlertaService).
 * Assim a tela funciona mesmo sem linhas em alerta_registro.
 */
@Service
public class AlertaHistoricoService {

    private static final ZoneId TZ = FusoHorarioConfig.BRASIL;

    private final LeituraRepository leituraRepository;

    public AlertaHistoricoService(LeituraRepository leituraRepository) {
        this.leituraRepository = leituraRepository;
    }

    /**
     * @param nosPermitidos {@code null} = admin (todos os nós);
     *                      vazio = piscicultor sem tanque;
     *                      preenchido = só esses nós.
     */
    public Page<AlertaViewDTO> listar(
            String tipo,
            String nivel,
            Integer ano,
            Integer mes,
            Pageable pageable,
            Set<String> nosPermitidos) {

        if (nosPermitidos != null && nosPermitidos.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        long inicio;
        long fim;
        if (ano != null && mes != null) {
            YearMonth ym = YearMonth.of(ano, mes);
            inicio = ym.atDay(1).atStartOfDay(TZ).toEpochSecond();
            fim = ym.plusMonths(1).atDay(1).atStartOfDay(TZ).toEpochSecond() - 1;
        } else if (ano != null) {
            inicio = YearMonth.of(ano, 1).atDay(1).atStartOfDay(TZ).toEpochSecond();
            fim = YearMonth.of(ano, 12).atEndOfMonth().atTime(23, 59, 59).atZone(TZ).toEpochSecond();
        } else {
            inicio = LocalDateTime.of(2021, 1, 1, 0, 0).atZone(TZ).toEpochSecond();
            fim = LocalDateTime.of(2030, 12, 31, 23, 59).atZone(TZ).toEpochSecond();
        }

        String tipoFiltro = blankToNull(tipo);
        String nivelFiltro = blankToNull(nivel);

        int page = pageable.getPageNumber();
        int size = pageable.getPageSize();
        int needSkip = page * size;
        int batchSize = Math.max(200, size * 8);

        List<AlertaViewDTO> pageItems = new ArrayList<>();
        int skipped = 0;
        long cursorFim = fim;
        int safety = 0;

        while (pageItems.size() < size && safety < 40) {
            safety++;
            List<Leitura> lote = buscarCandidatos(inicio, cursorFim, batchSize, nosPermitidos);
            if (lote.isEmpty()) {
                break;
            }
            for (Leitura l : lote) {
                List<AlertaViewDTO> gerados = expandir(l);
                for (AlertaViewDTO a : gerados) {
                    if (tipoFiltro != null && !tipoFiltro.equalsIgnoreCase(a.getTipo())) {
                        continue;
                    }
                    if (nivelFiltro != null && !nivelFiltro.equalsIgnoreCase(a.getNivel())) {
                        continue;
                    }
                    if (skipped < needSkip) {
                        skipped++;
                        continue;
                    }
                    if (pageItems.size() < size) {
                        pageItems.add(a);
                    }
                }
            }
            Long lastTs = lote.get(lote.size() - 1).getTs();
            if (lastTs == null || lastTs <= inicio) {
                break;
            }
            cursorFim = normalizeTs(lastTs) - 1;
            if (lote.size() < batchSize) {
                break;
            }
        }

        long total;
        if (pageItems.size() < size) {
            total = needSkip + pageItems.size();
        } else {
            total = (page + 2L) * size;
        }

        return new PageImpl<>(pageItems, pageable, Math.max(total, pageItems.size()));
    }

    public List<Integer> listarAnos(Set<String> nosPermitidos) {
        if (nosPermitidos != null && nosPermitidos.isEmpty()) {
            return List.of();
        }
        if (nosPermitidos == null) {
            return leituraRepository.listarAnosComLeitura();
        }
        return leituraRepository.listarAnosComLeituraPorNos(nosPermitidos);
    }

    private List<Leitura> buscarCandidatos(
            long inicio, long fim, int limite, Set<String> nosPermitidos) {
        if (nosPermitidos == null) {
            return leituraRepository.findAlertCandidates(inicio, fim, limite);
        }
        return leituraRepository.findAlertCandidatesPorNos(inicio, fim, nosPermitidos, limite);
    }

    private List<AlertaViewDTO> expandir(Leitura l) {
        List<AlertaViewDTO> out = new ArrayList<>();
        LocalDateTime quando = dataHora(l);
        String node = l.getNodeId();

        if (l.getPh() != null && (l.getPh() < AlertaService.PH_MIN || l.getPh() > AlertaService.PH_MAX)) {
            out.add(view(quando, "PH", "pH fora da faixa (6.5–8.5)", "CRITICO", node));
        }
        if (l.getWt() != null) {
            if (l.getWt() > AlertaService.TEMP_MAX) {
                out.add(view(quando, "TEMPERATURA", "Temperatura da água elevada", "CRITICO", node));
            } else if (l.getWt() < AlertaService.TEMP_MIN) {
                out.add(view(quando, "TEMPERATURA", "Temperatura da água baixa", "ALERTA", node));
            }
        }
        if (l.getTu() != null && l.getTu() > AlertaService.TURBIDEZ_LIMITE) {
            out.add(view(quando, "TURBIDEZ", "Turbidez elevada", "ALERTA", node));
        }
        if (l.getTds() != null && l.getTds() > AlertaService.TDS_LIMITE) {
            out.add(view(quando, "TDS", "TDS elevado", "ALERTA", node));
        }
        if (l.getRn() != null && l.getRn() < AlertaService.CHUVA_LIMITE) {
            out.add(view(quando, "CHUVA", "Chuva detectada", "ALERTA", node));
        }
        return out;
    }

    private static AlertaViewDTO view(LocalDateTime dh, String tipo, String msg, String nivel, String node) {
        return AlertaViewDTO.builder()
                .dataHora(dh)
                .tipo(tipo)
                .mensagem(msg)
                .nivel(nivel)
                .nodeId(node)
                .build();
    }

    private LocalDateTime dataHora(Leitura l) {
        if (l.getTs() == null || l.getTs() <= 0) {
            return LocalDateTime.now(TZ);
        }
        long epoch = normalizeTs(l.getTs());
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), TZ);
    }

    private static long normalizeTs(long ts) {
        return ts > 10_000_000_000L ? ts / 1000 : ts;
    }

    private static String blankToNull(String s) {
        if (s == null || s.isBlank()) return null;
        return s.trim();
    }
}
