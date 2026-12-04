package com.aquasense.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tanque")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Tanque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    /** Código do nó LoRa (campo JSON {@code id}, ex: N1). */
    @Column(name = "codigo_no", unique = true)
    private String codigoNo;

    private String descricao;
    private String endereco;
    private String cidade;
    private String estado;
    private String pais = "Brasil";

    /** Coordenadas geográficas (qualquer lugar do mundo). */
    private Double latitude;
    private Double longitude;

    private Double areaM2;
    private String especie;

    private boolean ativo = true;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id")
    @JsonIgnoreProperties({"password"})
    private Usuario usuario;
}
