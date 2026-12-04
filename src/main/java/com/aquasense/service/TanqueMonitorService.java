package com.aquasense.service;

import com.aquasense.dto.LeituraResponseDTO;
import com.aquasense.dto.TanqueMapaDTO;
import com.aquasense.model.Leitura;
import com.aquasense.model.StatusTanque;
import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.LeituraRepository;
import com.aquasense.repository.TanqueRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TanqueMonitorService {

    private final TanqueRepository tanqueRepository;
    private final LeituraRepository leituraRepository;
    private final QualidadeService qualidadeService;
    private final LeituraQueryService queryService;

    public TanqueMonitorService(
            TanqueRepository tanqueRepository,
            LeituraRepository leituraRepository,
            QualidadeService qualidadeService,
            LeituraQueryService queryService) {
        this.tanqueRepository = tanqueRepository;
        this.leituraRepository = leituraRepository;
        this.qualidadeService = qualidadeService;
        this.queryService = queryService;
    }

    public List<TanqueMapaDTO> listarParaMapa(Usuario usuarioLogado) {
        List<Tanque> tanques;
        if ("ADMIN".equals(usuarioLogado.getRole())) {
            tanques = tanqueRepository.findByAtivoTrueOrderByNomeAsc();
        } else {
            tanques = tanqueRepository.findByUsuarioIdOrderByNomeAsc(usuarioLogado.getId())
                    .stream().filter(Tanque::isAtivo).toList();
        }

        List<TanqueMapaDTO> resultado = new ArrayList<>();
        for (Tanque t : tanques) {
            if (t.getLatitude() == null || t.getLongitude() == null) {
                continue;
            }
            resultado.add(montar(t));
        }
        return resultado;
    }

    public Optional<TanqueMapaDTO> detalhe(Long tanqueId, Usuario usuarioLogado) {
        return tanqueRepository.findById(tanqueId)
                .filter(t -> podeVer(t, usuarioLogado))
                .map(this::montar);
    }

    public TanqueMapaDTO montar(Tanque t) {
        Optional<Leitura> ultima = t.getCodigoNo() != null
                ? leituraRepository.findFirstByNodeIdOrderByTsDesc(t.getCodigoNo())
                : Optional.empty();

        Integer score = ultima.map(qualidadeService::calcularScore).orElse(null);
        Long ts = ultima.map(Leitura::getTs).orElse(null);
        StatusTanque status = StatusTanque.resolver(score, ts);
        LeituraResponseDTO leituraDto = ultima.map(queryService::toResponse).orElse(null);
        // Em offline, ainda mostra o último score conhecido (se houver)
        Integer qualidadeExibida = status == StatusTanque.CINZA ? null : score;
        return TanqueMapaDTO.base(t, status, qualidadeExibida, leituraDto);
    }

    public boolean podeVer(Tanque t, Usuario u) {
        if (u == null) return false;
        if ("ADMIN".equals(u.getRole())) return true;
        return t.getUsuario() != null && t.getUsuario().getId().equals(u.getId());
    }
}
