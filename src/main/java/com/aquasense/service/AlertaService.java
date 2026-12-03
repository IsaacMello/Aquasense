package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.model.Alerta;
import com.aquasense.model.AlertaRegistro;
import com.aquasense.model.Leitura;
import com.aquasense.repository.AlertaRegistroRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AlertaService {

    public static final double CHUVA_LIMITE = 500;
    public static final double TURBIDEZ_LIMITE = 50;
    public static final double TDS_LIMITE = 800;
    public static final double TEMP_MAX = 32;
    public static final double TEMP_MIN = 22;
    public static final double PH_MIN = 6.5;
    public static final double PH_MAX = 8.5;

    private final AlertaRegistroRepository registroRepository;

    public AlertaService(AlertaRegistroRepository registroRepository) {
        this.registroRepository = registroRepository;
    }

    public List<Alerta> analisar(Leitura l) {
        List<Alerta> alertas = new ArrayList<>();

        if (l.getPh() != null && (l.getPh() < PH_MIN || l.getPh() > PH_MAX)) {
            alertas.add(new Alerta("PH", "pH fora da faixa (6.5–8.5)", "CRITICO"));
        }

        if (l.getWt() != null) {
            if (l.getWt() > TEMP_MAX) {
                alertas.add(new Alerta("TEMPERATURA", "Temperatura da água elevada", "CRITICO"));
            } else if (l.getWt() < TEMP_MIN) {
                alertas.add(new Alerta("TEMPERATURA", "Temperatura da água baixa", "ALERTA"));
            }
        }

        if (l.getTu() != null && l.getTu() > TURBIDEZ_LIMITE) {
            alertas.add(new Alerta("TURBIDEZ", "Turbidez elevada", "ALERTA"));
        }

        if (l.getTds() != null && l.getTds() > TDS_LIMITE) {
            alertas.add(new Alerta("TDS", "TDS elevado", "ALERTA"));
        }

        if (l.getRn() != null && l.getRn() < CHUVA_LIMITE) {
            alertas.add(new Alerta("CHUVA", "Chuva detectada", "ALERTA"));
        }

        LocalDateTime momento = dataHora(l);
        for (Alerta a : alertas) {
            AlertaRegistro r = new AlertaRegistro();
            r.setTipo(a.getTipo());
            r.setMensagem(a.getMensagem());
            r.setNivel(a.getNivel());
            r.setDataHora(momento);
            registroRepository.save(r);
        }

        return alertas;
    }

    private LocalDateTime dataHora(Leitura l) {
        if (l.getTs() == null || l.getTs() <= 0) {
            return LocalDateTime.now(FusoHorarioConfig.BRASIL);
        }
        long epoch = l.getTs() > 10_000_000_000L ? l.getTs() / 1000 : l.getTs();
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), FusoHorarioConfig.BRASIL);
    }
}
