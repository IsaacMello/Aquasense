package com.aquasense.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @JsonIgnore
    private String password;

    /** ADMIN | PISCICULTOR */
    @Column(nullable = false)
    private String role;

    private String nomeCompleto;
    private String email;
    private String telefone;
    private String documento;
    private String propriedade;
    private String cidade;
    private String estado;
    private String pais = "Brasil";
    private String observacoes;
    private boolean ativo = true;
}
