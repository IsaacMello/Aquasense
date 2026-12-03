package com.aquasense.dto;

import com.aquasense.model.StatusTanque;
import com.aquasense.model.Tanque;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TanqueMapaDTO {

    private Long id;
    private String nome;
    private String codigoNo;
    private String descricao;
    private String endereco;
    private String cidade;
    private String estado;
    private String pais;
    private Double latitude;
    private Double longitude;
    private String especie;
    private Long piscicultorId;
    private String piscicultorNome;
    private StatusTanque status;
    private String statusRotulo;
    private String statusDescricao;
    private String statusCor;
    private Integer qualidade;
    private LeituraResponseDTO ultimaLeitura;

    public static TanqueMapaDTO base(Tanque t, StatusTanque status, Integer qualidade, LeituraResponseDTO ultima) {
        return TanqueMapaDTO.builder()
                .id(t.getId())
                .nome(t.getNome())
                .codigoNo(t.getCodigoNo())
                .descricao(t.getDescricao())
                .endereco(t.getEndereco())
                .cidade(t.getCidade())
                .estado(t.getEstado())
                .pais(t.getPais())
                .latitude(t.getLatitude())
                .longitude(t.getLongitude())
                .especie(t.getEspecie())
                .piscicultorId(t.getUsuario() != null ? t.getUsuario().getId() : null)
                .piscicultorNome(t.getUsuario() != null
                        ? (t.getUsuario().getNomeCompleto() != null
                            ? t.getUsuario().getNomeCompleto()
                            : t.getUsuario().getUsername())
                        : null)
                .status(status)
                .statusRotulo(status.getRotulo())
                .statusDescricao(status.getDescricao())
                .statusCor(status.getCor())
                .qualidade(qualidade)
                .ultimaLeitura(ultima)
                .build();
    }
}
