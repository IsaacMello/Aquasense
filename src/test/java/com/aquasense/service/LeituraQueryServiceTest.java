package com.aquasense.service;

import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.model.Leitura;
import com.aquasense.model.Tanque;
import com.aquasense.repository.LeituraRepository;
import com.aquasense.repository.TanqueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeituraQueryServiceTest {

    @Mock private LeituraRepository leituraRepository;
    @Mock private TanqueRepository tanqueRepository;
    @Mock private QualidadeService qualidadeService;

    private LeituraQueryService service;

    @BeforeEach
    void setUp() {
        service = new LeituraQueryService(leituraRepository, tanqueRepository, qualidadeService);
    }

    @Test
    void historicoMapeiaCamposLora() {
        Leitura l = new Leitura();
        l.setSeq(1L);
        l.setNodeId("N1");
        l.setTs(1785331440L);
        l.setAt(29.4);
        l.setAh(71.2);
        l.setWt(28.1);
        l.setPh(7.42);
        l.setTds(412.0);
        l.setTu(24.8);
        l.setRn(378.0);

        Tanque tanque = new Tanque();
        tanque.setId(10L);
        tanque.setNome("Tanque Norte 1");
        tanque.setCodigoNo("N1");

        when(leituraRepository.findTop50ByNodeIdOrderByTsDesc("N1")).thenReturn(List.of(l));
        when(tanqueRepository.findByCodigoNo("N1")).thenReturn(Optional.of(tanque));
        when(qualidadeService.calcularScore(l)).thenReturn(90);

        List<LeituraResponseDTO> lista = service.historico("N1");

        assertEquals(1, lista.size());
        LeituraResponseDTO dto = lista.get(0);
        assertEquals("N1", dto.getNodeId());
        assertEquals(28.1, dto.getTemperaturaAgua());
        assertEquals(7.42, dto.getPh());
        assertEquals(378.0, dto.getChuva());
        assertTrue(dto.isChovendo());
        assertEquals(90, dto.getQualidade());
        assertEquals(10L, dto.getTanqueId());
        assertEquals("-03:00", dto.getDataHora().getOffset().toString());
    }

    @Test
    void historicoDoN2NaoReutilizaLeiturasDoN1() {
        when(leituraRepository.findTop50ByNodeIdOrderByTsDesc("N2"))
                .thenReturn(List.of());

        List<LeituraResponseDTO> lista = service.historico("N2");

        assertTrue(lista.isEmpty());
        verify(leituraRepository).findTop50ByNodeIdOrderByTsDesc("N2");
    }

    @Test
    void tendenciaEstavelComPoucosDados() {
        when(leituraRepository.findTop5ByOrderByTsDesc()).thenReturn(List.of());
        assertEquals("ESTÁVEL", service.calcularTendencia(null));
    }

    @Test
    void historicoPeriodoPequenoDevolveTodasAsLeituras() {
        Leitura a = leitura("N1", 1L, 1000L, 28.0);
        Leitura b = leitura("N1", 2L, 1060L, 28.2);
        Tanque tanque = tanqueN1();

        when(leituraRepository.contarPorNoEPeriodo("N1", 1000L, 2000L)).thenReturn(2L);
        when(leituraRepository.findByNodeIdAndTsBetweenOrderByTsAsc("N1", 1000L, 2000L))
                .thenReturn(List.of(a, b));
        when(tanqueRepository.findByCodigoNo("N1")).thenReturn(Optional.of(tanque));
        when(qualidadeService.calcularScore(a)).thenReturn(90);
        when(qualidadeService.calcularScore(b)).thenReturn(88);

        List<LeituraResponseDTO> lista = service.historicoPeriodo("N1", 1000L, 2000L);

        assertEquals(2, lista.size());
        assertEquals(1000L, lista.get(0).getTs());
        assertEquals(1060L, lista.get(1).getTs());
        assertEquals(10L, lista.get(0).getTanqueId());
        assertEquals("Tanque Norte 1", lista.get(1).getTanqueNome());
        verify(leituraRepository, never()).findAmostraPeriodoPorNo(
                anyString(), anyLong(), anyLong(), anyInt(), anyLong());
        verify(tanqueRepository, times(1)).findByCodigoNo("N1");
    }

    @Test
    void historicoPeriodoGrandeAmostraNoBancoSemCarregarTudo() {
        Leitura primeira = leitura("N1", 1L, 1000L, 27.5);
        Leitura ultima = leitura("N1", 3000L, 4000L, 29.0);
        Tanque tanque = tanqueN1();

        when(leituraRepository.contarPorNoEPeriodo("N1", 1000L, 4000L)).thenReturn(3000L);
        when(leituraRepository.findAmostraPeriodoPorNo("N1", 1000L, 4000L, 2, 3000L))
                .thenReturn(List.of(primeira, ultima));
        when(tanqueRepository.findByCodigoNo("N1")).thenReturn(Optional.of(tanque));
        when(qualidadeService.calcularScore(primeira)).thenReturn(91);
        when(qualidadeService.calcularScore(ultima)).thenReturn(87);

        List<LeituraResponseDTO> lista = service.historicoPeriodo("N1", 4000L, 1000L);

        assertEquals(2, lista.size());
        assertEquals(1000L, lista.get(0).getTs());
        assertEquals(4000L, lista.get(1).getTs());
        verify(leituraRepository, never()).findByNodeIdAndTsBetweenOrderByTsAsc(
                anyString(), anyLong(), anyLong());
        verify(leituraRepository).findAmostraPeriodoPorNo("N1", 1000L, 4000L, 2, 3000L);
        verify(tanqueRepository, times(1)).findByCodigoNo("N1");
    }

    @Test
    void historicoPeriodoSemNoAmostraTodosEResolveTanquePorNoDistinto() {
        Leitura n1 = leitura("N1", 1L, 1000L, 28.0);
        Leitura n2 = leitura("N2", 2L, 1100L, 27.0);
        Leitura n1b = leitura("N1", 3L, 1200L, 28.4);

        Tanque tanqueN1 = tanqueN1();
        Tanque tanqueN2 = new Tanque();
        tanqueN2.setId(20L);
        tanqueN2.setNome("Tanque Sul");
        tanqueN2.setCodigoNo("N2");

        when(leituraRepository.contarPorPeriodo(1000L, 5000L)).thenReturn(4000L);
        when(leituraRepository.findAmostraPeriodo(1000L, 5000L, 3, 4000L))
                .thenReturn(List.of(n1, n2, n1b));
        when(tanqueRepository.findByCodigoNo("N1")).thenReturn(Optional.of(tanqueN1));
        when(tanqueRepository.findByCodigoNo("N2")).thenReturn(Optional.of(tanqueN2));
        when(qualidadeService.calcularScore(any())).thenReturn(80);

        List<LeituraResponseDTO> lista = service.historicoPeriodo(null, 1000L, 5000L);

        assertEquals(3, lista.size());
        assertEquals(10L, lista.get(0).getTanqueId());
        assertEquals(20L, lista.get(1).getTanqueId());
        assertEquals(10L, lista.get(2).getTanqueId());
        verify(leituraRepository, never()).findByTsBetweenOrderByTsAsc(anyLong(), anyLong());
        verify(tanqueRepository, times(1)).findByCodigoNo("N1");
        verify(tanqueRepository, times(1)).findByCodigoNo("N2");
    }

    @Test
    void historicoPeriodoVazioNaoConsultaLeituras() {
        when(leituraRepository.contarPorNoEPeriodo("N1", 1L, 2L)).thenReturn(0L);

        List<LeituraResponseDTO> lista = service.historicoPeriodo("N1", 1L, 2L);

        assertTrue(lista.isEmpty());
        verify(leituraRepository, never()).findByNodeIdAndTsBetweenOrderByTsAsc(
                anyString(), anyLong(), anyLong());
        verify(leituraRepository, never()).findAmostraPeriodoPorNo(
                anyString(), anyLong(), anyLong(), anyInt(), anyLong());
    }

    private static Leitura leitura(String nodeId, long seq, long ts, double wt) {
        Leitura l = new Leitura();
        l.setSeq(seq);
        l.setNodeId(nodeId);
        l.setTs(ts);
        l.setWt(wt);
        l.setPh(7.4);
        l.setTds(400.0);
        l.setTu(20.0);
        l.setRn(700.0);
        return l;
    }

    private static Tanque tanqueN1() {
        Tanque tanque = new Tanque();
        tanque.setId(10L);
        tanque.setNome("Tanque Norte 1");
        tanque.setCodigoNo("N1");
        return tanque;
    }
}
