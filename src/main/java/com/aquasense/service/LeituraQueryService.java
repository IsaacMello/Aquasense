package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.model.Leitura;
import com.aquasense.model.Tanque;
import com.aquasense.repository.LeituraRepository;
import com.aquasense.repository.TanqueRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Consultas de leitura a partir do banco.
 */
@Service
public class LeituraQueryService {

    static final int MAX_PONTOS_HISTORICO = 1500;

    private final LeituraRepository leituraRepository;
    private final TanqueRepository tanqueRepository;
    private final QualidadeService qualidadeService;

    public LeituraQueryService(
            LeituraRepository leituraRepository,
            TanqueRepository tanqueRepository,
            QualidadeService qualidadeService) {
        this.leituraRepository = leituraRepository;
        this.tanqueRepository = tanqueRepository;
        this.qualidadeService = qualidadeService;
    }

    public LeituraResponseDTO toResponse(Leitura l) {
        Tanque tanque = resolverTanque(l.getNodeId());
        return LeituraResponseDTO.from(l, tanque, qualidadeService.calcularScore(l));
    }

    public Optional<LeituraResponseDTO> ultima(String nodeId) {
        Optional<Leitura> opt = (nodeId != null && !nodeId.isBlank())
                ? leituraRepository.findFirstByNodeIdOrderByTsDesc(nodeId)
                : leituraRepository.findFirstByOrderBySeqDesc();
        return opt.map(this::toResponse);
    }

    public List<LeituraResponseDTO> historico(String nodeId) {
        List<Leitura> lista = (nodeId != null && !nodeId.isBlank())
                ? leituraRepository.findTop50ByNodeIdOrderByTsDesc(nodeId)
                : leituraRepository.findTop50ByOrderByTsDesc();
        return lista.stream().map(this::toResponse).toList();
    }

    public List<LeituraResponseDTO> historicoPeriodo(String nodeId, long inicioTs, long fimTs) {
        long ini = Math.min(inicioTs, fimTs);
        long fim = Math.max(inicioTs, fimTs);
        boolean porNo = nodeId != null && !nodeId.isBlank();
        long total = porNo
                ? leituraRepository.contarPorNoEPeriodo(nodeId, ini, fim)
                : leituraRepository.contarPorPeriodo(ini, fim);
        if (total == 0) {
            return List.of();
        }

        List<Leitura> lista;
        if (total <= MAX_PONTOS_HISTORICO) {
            lista = porNo
                    ? leituraRepository.findByNodeIdAndTsBetweenOrderByTsAsc(nodeId, ini, fim)
                    : leituraRepository.findByTsBetweenOrderByTsAsc(ini, fim);
        } else {
            // Amostra no banco para o gráfico (~1500 pontos) sem carregar o período inteiro.
            int passo = (int) Math.ceil(total / (double) MAX_PONTOS_HISTORICO);
            lista = porNo
                    ? leituraRepository.findAmostraPeriodoPorNo(nodeId, ini, fim, passo, total)
                    : leituraRepository.findAmostraPeriodo(ini, fim, passo, total);
        }
        return mapearComTanque(lista);
    }

    public Double mediaHoje(String nodeId) {
        LocalDate hoje = LocalDate.now(FusoHorarioConfig.BRASIL);
        long inicio = hoje.atStartOfDay(FusoHorarioConfig.BRASIL).toEpochSecond();
        long fim = hoje.plusDays(1).atStartOfDay(FusoHorarioConfig.BRASIL).toEpochSecond();
        if (nodeId != null && !nodeId.isBlank()) {
            return leituraRepository.mediaWtEntrePorNo(nodeId, inicio, fim);
        }
        return leituraRepository.mediaWtEntre(inicio, fim);
    }

    public String calcularTendencia(String nodeId) {
        List<Leitura> lista = (nodeId != null && !nodeId.isBlank())
                ? leituraRepository.findTop5ByNodeIdOrderByTsDesc(nodeId)
                : leituraRepository.findTop5ByOrderByTsDesc();

        if (lista.size() < 2) {
            return "ESTÁVEL";
        }

        Double primeiro = lista.get(lista.size() - 1).getWt();
        Double ultimo = lista.get(0).getWt();
        if (primeiro == null || ultimo == null) {
            return "ESTÁVEL";
        }

        double diff = ultimo - primeiro;
        if (diff > 1) return "SUBINDO";
        if (diff < -1) return "DESCENDO";
        return "ESTÁVEL";
    }

    public Tanque resolverTanque(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) {
            return null;
        }
        return tanqueRepository.findByCodigoNo(nodeId.trim()).orElse(null);
    }

    /**
     * Resolve o tanque uma vez por nó distinto, em vez de uma consulta por leitura.
     */
    private List<LeituraResponseDTO> mapearComTanque(List<Leitura> lista) {
        Map<String, Tanque> tanquesPorNo = new HashMap<>();
        List<LeituraResponseDTO> resposta = new ArrayList<>(lista.size());
        for (Leitura leitura : lista) {
            String chave = leitura.getNodeId() == null ? "" : leitura.getNodeId().trim();
            Tanque tanque = tanquesPorNo.computeIfAbsent(
                    chave,
                    codigo -> resolverTanque(codigo.isEmpty() ? null : codigo));
            resposta.add(LeituraResponseDTO.from(
                    leitura, tanque, qualidadeService.calcularScore(leitura)));
        }
        return resposta;
    }

    public Optional<String> nodeIdPorTanqueId(Long tanqueId) {
        if (tanqueId == null) {
            return Optional.empty();
        }
        return tanqueRepository.findById(tanqueId).map(Tanque::getCodigoNo);
    }
}
