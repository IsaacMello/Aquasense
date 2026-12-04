package com.aquasense.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AlertaViewDTO {
    private LocalDateTime dataHora;
    private String tipo;
    private String mensagem;
    private String nivel;
    private String nodeId;
}
