package com.aquasense.dto;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.model.Leitura;
import com.aquasense.model.Tanque;
import com.aquasense.service.AlertaService;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.OffsetDateTime;

@Data
@Builder
public class LeituraResponseDTO {

    private Long seq;
    private String nodeId;
    private Long tanqueId;
    private String tanqueNome;
    private Long ts;
    private OffsetDateTime dataHora;
    private Double temperaturaAr;
    private Double umidadeAr;
    private Double temperaturaAgua;
    private Double ph;
    private Double turbidez;
    private Double tds;
    private Double chuva;
    private Integer qualidade;
    private boolean chovendo;

    public static LeituraResponseDTO from(Leitura l, Tanque tanque, Integer qualidade) {
        Double rn = l.getRn();
        boolean chovendo = rn != null && rn < AlertaService.CHUVA_LIMITE;
        OffsetDateTime dataHora = null;
        if (l.getTs() != null && l.getTs() > 0) {
            long epoch = l.getTs() > 10_000_000_000L ? l.getTs() / 1000 : l.getTs();
            dataHora = Instant.ofEpochSecond(epoch)
                    .atZone(FusoHorarioConfig.BRASIL)
                    .toOffsetDateTime();
        }

        return LeituraResponseDTO.builder()
                .seq(l.getSeq())
                .nodeId(l.getNodeId())
                .tanqueId(tanque != null ? tanque.getId() : null)
                .tanqueNome(tanque != null ? tanque.getNome() : null)
                .ts(l.getTs())
                .dataHora(dataHora)
                .temperaturaAr(l.getAt())
                .umidadeAr(l.getAh())
                .temperaturaAgua(l.getWt())
                .ph(l.getPh())
                .turbidez(l.getTu())
                .tds(l.getTds())
                .chuva(rn)
                .qualidade(qualidade)
                .chovendo(chovendo)
                .build();
    }
}
