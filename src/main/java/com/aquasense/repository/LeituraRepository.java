package com.aquasense.repository;

import com.aquasense.model.Leitura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeituraRepository extends JpaRepository<Leitura, Long> {

    Optional<Leitura> findFirstByOrderBySeqDesc();

    Optional<Leitura> findFirstByNodeIdOrderByTsDesc(String nodeId);

    List<Leitura> findTop50ByOrderByTsDesc();

    List<Leitura> findTop50ByNodeIdOrderByTsDesc(String nodeId);

    List<Leitura> findTop5ByOrderByTsDesc();

    List<Leitura> findTop5ByNodeIdOrderByTsDesc(String nodeId);

    List<Leitura> findBySeqGreaterThanOrderBySeqAsc(Long seq);

    @Query("""
            SELECT l FROM Leitura l
            WHERE l.nodeId = :nodeId AND l.ts >= :inicio AND l.ts <= :fim
            ORDER BY l.ts ASC
            """)
    List<Leitura> findByNodeIdAndTsBetweenOrderByTsAsc(
            @Param("nodeId") String nodeId,
            @Param("inicio") long inicio,
            @Param("fim") long fim);

    @Query("""
            SELECT l FROM Leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
            ORDER BY l.ts ASC
            """)
    List<Leitura> findByTsBetweenOrderByTsAsc(
            @Param("inicio") long inicio,
            @Param("fim") long fim);

    @Query(value = """
            SELECT * FROM leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
              AND (:nodeId IS NULL OR :nodeId = '' OR l.id = :nodeId)
            ORDER BY l.ts DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<Leitura> findParaExportacao(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeId") String nodeId,
            @Param("limite") int limite);

    @Query(value = """
            SELECT COUNT(*) FROM leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
              AND (:nodeId IS NULL OR :nodeId = '' OR l.id = :nodeId)
            """, nativeQuery = true)
    long contarParaExportacao(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeId") String nodeId);

    @Query("""
            SELECT AVG(l.wt) FROM Leitura l
            WHERE l.ts >= :inicio AND l.ts < :fim
            """)
    Double mediaWtEntre(@Param("inicio") long inicio, @Param("fim") long fim);

    @Query("""
            SELECT AVG(l.wt) FROM Leitura l
            WHERE l.nodeId = :nodeId AND l.ts >= :inicio AND l.ts < :fim
            """)
    Double mediaWtEntrePorNo(
            @Param("nodeId") String nodeId,
            @Param("inicio") long inicio,
            @Param("fim") long fim);

    @Query(value = """
            SELECT AVG(l.ph) FROM leitura l
            WHERE l.ts >= :inicio AND l.ts < :fim
              AND (:nodeId IS NULL OR :nodeId = '' OR l.id = :nodeId)
            """, nativeQuery = true)
    Double mediaPhEntre(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeId") String nodeId);

    @Query(value = """
            SELECT AVG(l.tds) FROM leitura l
            WHERE l.ts >= :inicio AND l.ts < :fim
              AND (:nodeId IS NULL OR :nodeId = '' OR l.id = :nodeId)
            """, nativeQuery = true)
    Double mediaTdsEntre(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeId") String nodeId);

    /** Leituras com algum parâmetro fora da faixa (candidatas a alerta), mais recentes primeiro. */
    @Query(value = """
            SELECT * FROM leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
              AND (
                   (l.rn IS NOT NULL AND l.rn < 500)
                OR (l.ph IS NOT NULL AND (l.ph < 6.5 OR l.ph > 8.5))
                OR (l.wt IS NOT NULL AND (l.wt > 32 OR l.wt < 22))
                OR (l.tu IS NOT NULL AND l.tu > 50)
                OR (l.tds IS NOT NULL AND l.tds > 800)
              )
            ORDER BY l.ts DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<Leitura> findAlertCandidates(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("limite") int limite);

    @Query(value = """
            SELECT * FROM leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
              AND (:nodeId IS NULL OR :nodeId = '' OR l.id = :nodeId)
              AND (
                   (l.rn IS NOT NULL AND l.rn < 500)
                OR (l.ph IS NOT NULL AND (l.ph < 6.5 OR l.ph > 8.5))
                OR (l.wt IS NOT NULL AND (l.wt > 32 OR l.wt < 22))
                OR (l.tu IS NOT NULL AND l.tu > 50)
                OR (l.tds IS NOT NULL AND l.tds > 800)
              )
            ORDER BY l.ts DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<Leitura> findAlertCandidatesFiltrado(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeId") String nodeId,
            @Param("limite") int limite);

    @Query(value = """
            SELECT * FROM leitura l
            WHERE l.ts >= :inicio AND l.ts <= :fim
              AND l.id IN (:nodeIds)
              AND (
                   (l.rn IS NOT NULL AND l.rn < 500)
                OR (l.ph IS NOT NULL AND (l.ph < 6.5 OR l.ph > 8.5))
                OR (l.wt IS NOT NULL AND (l.wt > 32 OR l.wt < 22))
                OR (l.tu IS NOT NULL AND l.tu > 50)
                OR (l.tds IS NOT NULL AND l.tds > 800)
              )
            ORDER BY l.ts DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<Leitura> findAlertCandidatesPorNos(
            @Param("inicio") long inicio,
            @Param("fim") long fim,
            @Param("nodeIds") Collection<String> nodeIds,
            @Param("limite") int limite);

    @Query(value = """
            SELECT DISTINCT YEAR(FROM_UNIXTIME(l.ts)) AS ano
            FROM leitura l
            WHERE l.ts IS NOT NULL AND l.ts > 0
            ORDER BY ano DESC
            """, nativeQuery = true)
    List<Integer> listarAnosComLeitura();

    @Query(value = """
            SELECT DISTINCT YEAR(FROM_UNIXTIME(l.ts)) AS ano
            FROM leitura l
            WHERE l.ts IS NOT NULL AND l.ts > 0
              AND l.id IN (:nodeIds)
            ORDER BY ano DESC
            """, nativeQuery = true)
    List<Integer> listarAnosComLeituraPorNos(@Param("nodeIds") Collection<String> nodeIds);
}
