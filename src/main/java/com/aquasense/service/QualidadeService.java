package com.aquasense.service;

import com.aquasense.model.Leitura;
import org.springframework.stereotype.Service;

@Service
public class QualidadeService {

    public int calcularScore(Leitura l) {
        int score = 100;

        if (l.getPh() != null && (l.getPh() < AlertaService.PH_MIN || l.getPh() > AlertaService.PH_MAX)) {
            score -= 30;
        }

        if (l.getWt() != null) {
            if (l.getWt() > AlertaService.TEMP_MAX) {
                score -= 20;
            } else if (l.getWt() < AlertaService.TEMP_MIN) {
                score -= 15;
            }
        }

        if (l.getTu() != null && l.getTu() > AlertaService.TURBIDEZ_LIMITE) {
            score -= 15;
        }

        if (l.getTds() != null && l.getTds() > AlertaService.TDS_LIMITE) {
            score -= 20;
        }

        if (l.getRn() != null && l.getRn() < AlertaService.CHUVA_LIMITE) {
            score -= 5;
        }

        return Math.max(score, 0);
    }
}
