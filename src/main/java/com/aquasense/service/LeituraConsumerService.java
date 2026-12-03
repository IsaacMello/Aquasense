package com.aquasense.service;

import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.model.Leitura;
import com.aquasense.repository.LeituraRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Consome novas linhas da tabela {@code leitura} (gravadas pelo gateway LoRa)
 * e publica no WebSocket para a interface ao vivo.
 */
@Service
public class LeituraConsumerService {

    private final LeituraRepository leituraRepository;
    private final LeituraQueryService queryService;
    private final AlertaService alertaService;
    private final QualidadeService qualidadeService;
    private final SimpMessagingTemplate template;
    private final AtomicLong ultimoSeq = new AtomicLong(0);
    private volatile boolean iniciado = false;

    public LeituraConsumerService(
            LeituraRepository leituraRepository,
            LeituraQueryService queryService,
            AlertaService alertaService,
            QualidadeService qualidadeService,
            SimpMessagingTemplate template) {
        this.leituraRepository = leituraRepository;
        this.queryService = queryService;
        this.alertaService = alertaService;
        this.qualidadeService = qualidadeService;
        this.template = template;
    }

    @Scheduled(fixedDelayString = "${aquasense.consumer.interval-ms:2000}")
    public void consumir() {
        if (!iniciado) {
            leituraRepository.findFirstByOrderBySeqDesc()
                    .ifPresent(l -> ultimoSeq.set(l.getSeq()));
            iniciado = true;
            return;
        }

        long cursor = ultimoSeq.get();
        List<Leitura> novas = leituraRepository.findBySeqGreaterThanOrderBySeqAsc(cursor);
        for (Leitura l : novas) {
            processar(l);
            ultimoSeq.set(l.getSeq());
        }
    }

    private void processar(Leitura l) {
        alertaService.analisar(l);
        int score = qualidadeService.calcularScore(l);
        LeituraResponseDTO dto = queryService.toResponse(l);
        template.convertAndSend("/topic/dados", dto);
        template.convertAndSend("/topic/qualidade", score);
        template.convertAndSend("/topic/node/" + l.getNodeId(), dto);
    }
}
