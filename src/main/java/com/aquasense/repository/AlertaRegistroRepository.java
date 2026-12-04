package com.aquasense.repository;

import com.aquasense.model.AlertaRegistro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AlertaRegistroRepository extends JpaRepository<AlertaRegistro, Long> {

    List<AlertaRegistro> findTop50ByOrderByDataHoraDesc();

    @Query("""
            SELECT a FROM AlertaRegistro a
            WHERE (:tipo IS NULL OR :tipo = '' OR a.tipo = :tipo)
              AND (:nivel IS NULL OR :nivel = '' OR a.nivel = :nivel)
              AND (:ano IS NULL OR YEAR(a.dataHora) = :ano)
              AND (:mes IS NULL OR MONTH(a.dataHora) = :mes)
            """)
    Page<AlertaRegistro> filtrar(
            @Param("tipo") String tipo,
            @Param("nivel") String nivel,
            @Param("ano") Integer ano,
            @Param("mes") Integer mes,
            Pageable pageable);

    @Query("SELECT DISTINCT YEAR(a.dataHora) FROM AlertaRegistro a ORDER BY YEAR(a.dataHora) DESC")
    List<Integer> listarAnos();
}
