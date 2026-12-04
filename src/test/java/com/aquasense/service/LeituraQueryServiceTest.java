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
}
