package com.aquasense.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Persistência no formato LoRa (escrita pelo gateway de sensores):
 * {"id":"N1","ts":...,"at":...,"ah":...,"wt":...,"ph":...,"tds":...,"tu":...,"rn":...}
 *
 * O AquaSense apenas lê esta tabela.
 */
@Entity
@Table(name = "leitura", indexes = {
        @Index(name = "idx_leitura_ts", columnList = "ts"),
        @Index(name = "idx_leitura_node", columnList = "id")
})
@Getter
@Setter
@NoArgsConstructor
public class Leitura {

    /** Chave técnica do banco (auto). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    private Long seq;

    /** Código do nó LoRa (campo JSON "id", ex: N1). */
    @Column(name = "id", nullable = false, length = 32)
    private String nodeId;

    /** Timestamp Unix em segundos (campo JSON "ts"). */
    @Column(name = "ts", nullable = false)
    private Long ts;

    /** Temperatura do ar (°C). */
    @Column(name = "at")
    private Double at;

    /** Umidade do ar (%). */
    @Column(name = "ah")
    private Double ah;

    /** Temperatura da água (°C). */
    @Column(name = "wt")
    private Double wt;

    @Column(name = "ph")
    private Double ph;

    @Column(name = "tds")
    private Double tds;

    /** Turbidez. */
    @Column(name = "tu")
    private Double tu;

    /** Sensor de chuva FC37 (analógico). */
    @Column(name = "rn")
    private Double rn;
}
