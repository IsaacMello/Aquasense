package com.aquasense.service;

import com.aquasense.model.Leitura;
import com.aquasense.repository.LeituraRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class PrevisaoService {

    private final LeituraRepository repository;

    public PrevisaoService(LeituraRepository repository) {
        this.repository = repository;
    }

    public Double preverTemperatura(String nodeId) {
        List<Double> ys = temperaturas(nodeId);
        if (ys.size() < 2) {
            return null;
        }

        int n = ys.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;

        for (int i = 0; i < n; i++) {
            double x = i;
            double y = ys.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }

        double denom = n * sumX2 - sumX * sumX;
        if (denom == 0) {
            return ys.get(n - 1);
        }

        double a = (n * sumXY - sumX * sumY) / denom;
        double b = (sumY - a * sumX) / n;
        return a * (n + 2) + b;
    }

    public String preverRiscoTemperatura(String nodeId) {
        List<Double> ys = temperaturas(nodeId);
        if (ys.size() < 2) {
            return "SEM DADOS";
        }

        int n = ys.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;

        for (int i = 0; i < n; i++) {
            double x = i;
            double y = ys.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }

        double denom = n * sumX2 - sumX * sumX;
        if (denom == 0) {
            return "ESTÁVEL";
        }

        double a = (n * sumXY - sumX * sumY) / denom;
        double b = (sumY - a * sumX) / n;

        for (int i = 1; i <= 5; i++) {
            double futuro = a * (n + i) + b;
            if (futuro > AlertaService.TEMP_MAX) {
                return "CRÍTICO EM BREVE (" + i + " ciclos)";
            }
        }
        return "ESTÁVEL";
    }

    private List<Double> temperaturas(String nodeId) {
        List<Leitura> lista = (nodeId != null && !nodeId.isBlank())
                ? repository.findTop5ByNodeIdOrderByTsDesc(nodeId)
                : repository.findTop5ByOrderByTsDesc();

        List<Leitura> copia = new ArrayList<>(lista);
        Collections.reverse(copia);

        List<Double> ys = new ArrayList<>();
        for (Leitura s : copia) {
            if (s.getWt() != null) {
                ys.add(s.getWt());
            }
        }
        return ys;
    }
}
