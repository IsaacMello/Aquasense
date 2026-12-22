package com.aquasense.service;

import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.model.Leitura;
import com.aquasense.model.Tanque;
import com.aquasense.repository.LeituraRepository;
import com.aquasense.repository.TanqueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class LeituraHistoricoPeriodoTest {

    private static final String NO = "NHIST";
    private static final long INICIO = 1_700_000_000L;

    @Autowired
    private LeituraQueryService queryService;
    @Autowired
    private LeituraRepository leituraRepository;
    @Autowired
    private TanqueRepository tanqueRepository;

    @BeforeEach
    void prepararTanque() {
        tanqueRepository.findByCodigoNo(NO).orElseGet(() -> {
            Tanque tanque = new Tanque();
            tanque.setNome("Tanque Histórico");
            tanque.setCodigoNo(NO);
            tanque.setAtivo(true);
            return tanqueRepository.save(tanque);
        });
    }

    @Test
    void periodoPequenoDevolveTodasAsLeiturasEmOrdem() {
        gravarLeituras(12, INICIO);

        List<LeituraResponseDTO> lista = queryService.historicoPeriodo(NO, INICIO, INICIO + 12 * 60L);

        assertEquals(12, lista.size());
        assertEquals(INICIO, lista.get(0).getTs());
        assertEquals(INICIO + 11 * 60L, lista.get(11).getTs());
        assertEquals("Tanque Histórico", lista.get(0).getTanqueNome());
        for (int i = 1; i < lista.size(); i++) {
            assertTrue(lista.get(i).getTs() >= lista.get(i - 1).getTs());
        }
    }

    @Test
    void periodoGrandeAmostraNoBancoELimitaPontos() {
        int total = 3200;
        gravarLeituras(total, INICIO);
        long fim = INICIO + (total - 1L) * 60L;

        assertEquals(total, leituraRepository.contarPorNoEPeriodo(NO, INICIO, fim));

        List<LeituraResponseDTO> lista = queryService.historicoPeriodo(NO, INICIO, fim);

        assertFalse(lista.isEmpty());
        assertTrue(lista.size() <= LeituraQueryService.MAX_PONTOS_HISTORICO + 1,
                "a amostra deve ficar perto de 1500 pontos, veio " + lista.size());
        assertTrue(lista.size() < total);
        assertEquals(INICIO, lista.get(0).getTs());
        assertEquals(fim, lista.get(lista.size() - 1).getTs());
        assertEquals("Tanque Histórico", lista.get(0).getTanqueNome());
        assertEquals(lista.get(0).getTanqueId(), lista.get(lista.size() - 1).getTanqueId());
        for (int i = 1; i < lista.size(); i++) {
            assertTrue(lista.get(i).getTs() > lista.get(i - 1).getTs());
        }
    }

    private void gravarLeituras(int quantidade, long inicioTs) {
        List<Leitura> lote = new ArrayList<>(quantidade);
        for (int i = 0; i < quantidade; i++) {
            Leitura l = new Leitura();
            l.setNodeId(NO);
            l.setTs(inicioTs + i * 60L);
            l.setWt(27.0 + (i % 10) * 0.1);
            l.setPh(7.4);
            l.setTds(410.0);
            l.setTu(22.0);
            l.setRn(700.0);
            lote.add(l);
        }
        leituraRepository.saveAll(lote);
        leituraRepository.flush();
    }
}
