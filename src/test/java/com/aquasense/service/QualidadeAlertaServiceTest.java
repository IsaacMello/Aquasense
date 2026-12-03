package com.aquasense.service;

import com.aquasense.model.Alerta;
import com.aquasense.model.Leitura;
import com.aquasense.repository.AlertaRegistroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class QualidadeAlertaServiceTest {

    @Mock
    private AlertaRegistroRepository registroRepository;

    private QualidadeService qualidadeService;
    private AlertaService alertaService;

    @BeforeEach
    void setUp() {
        qualidadeService = new QualidadeService();
        alertaService = new AlertaService(registroRepository);
    }

    @Test
    void scoreAltoParaLeituraIdeal() {
        assertEquals(100, qualidadeService.calcularScore(leituraIdeal()));
    }

    @Test
    void scorePenalizaPhCritico() {
        Leitura d = leituraIdeal();
        d.setPh(5.0);
        assertEquals(70, qualidadeService.calcularScore(d));
    }

    @Test
    void alertaDetectaChuva() {
        Leitura d = leituraIdeal();
        d.setRn(320.0);

        List<Alerta> alertas = alertaService.analisar(d);

        assertTrue(alertas.stream().anyMatch(a -> "CHUVA".equals(a.getTipo())));
        verify(registroRepository).save(any());
    }

    @Test
    void alertaPhForaDaFaixa() {
        Leitura d = leituraIdeal();
        d.setPh(9.2);

        List<Alerta> alertas = alertaService.analisar(d);

        assertTrue(alertas.stream().anyMatch(a ->
                "PH".equals(a.getTipo()) && "CRITICO".equals(a.getNivel())));
    }

    private Leitura leituraIdeal() {
        Leitura d = new Leitura();
        d.setNodeId("N1");
        d.setTs(1785331440L);
        d.setPh(7.4);
        d.setWt(28.0);
        d.setTu(24.8);
        d.setTds(412.0);
        d.setRn(780.0);
        return d;
    }
}
