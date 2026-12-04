package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.model.Leitura;
import com.aquasense.repository.AlertaRegistroRepository;
import com.aquasense.repository.LeituraRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private final LeituraRepository leituraRepository;
    private final AlertaRegistroRepository alertaRepo;
    private final QualidadeService qualidadeService;

    public DashboardService(
            LeituraRepository leituraRepository,
            AlertaRegistroRepository alertaRepo,
            QualidadeService qualidadeService) {
        this.leituraRepository = leituraRepository;
        this.alertaRepo = alertaRepo;
        this.qualidadeService = qualidadeService;
    }

    public double mediaTemperatura() {
        LocalDate hoje = LocalDate.now(FusoHorarioConfig.BRASIL);
        long inicio = hoje.atStartOfDay(FusoHorarioConfig.BRASIL).toEpochSecond();
        long fim = hoje.plusDays(1).atStartOfDay(FusoHorarioConfig.BRASIL).toEpochSecond();
        Double media = leituraRepository.mediaWtEntre(inicio, fim);
        return media != null ? media : 0;
    }

    public int totalAlertas() {
        return (int) alertaRepo.count();
    }

    public int qualidadeMedia() {
        List<Leitura> lista = leituraRepository.findTop50ByOrderByTsDesc();
        if (lista.isEmpty()) {
            return 0;
        }
        int soma = 0;
        for (Leitura d : lista) {
            soma += qualidadeService.calcularScore(d);
        }
        return soma / lista.size();
    }

    public String statusSistema() {
        int qualidade = qualidadeMedia();
        if (qualidade > 80) return "OK";
        if (qualidade > 50) return "ALERTA";
        return "CRÍTICO";
    }
}
