package com.traza.backend.repository;

import com.traza.backend.entity.EstadoLote;
import com.traza.backend.entity.Lote;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoteRepository extends JpaRepository<Lote, Long> {

    /**
     * Los insumos que alguna vez han tenido un lote con fecha. Sirve para
     * preseleccionar "No vence" en los que nunca la tuvieron: un saco de papa
     * no deberia obligar a elegir una fecha cada vez que se compra.
     */
    @Query("""
        SELECT DISTINCT l.insumo.id
        FROM Lote l
        WHERE l.empresa.id = :empresaId
          AND l.fechaVencimiento IS NOT NULL
    """)
    List<Long> insumosConVencimiento(@Param("empresaId") Long empresaId);


    @EntityGraph(attributePaths = {"insumo"})
    Optional<Lote> findByIdAndEmpresaId(Long id, Long empresaId);

    @EntityGraph(attributePaths = {"insumo"})
    List<Lote> findByInsumoIdAndEstadoOrderByFechaVencimientoAsc(Long insumoId, EstadoLote estado);

    @EntityGraph(attributePaths = {"insumo"})
    List<Lote> findByInsumoIdOrderByFechaVencimientoAsc(Long insumoId);

    boolean existsByCodigoAndEmpresaId(String codigo, Long empresaId);

    /**
     * Stock derivado de toda la empresa en una sola consulta agregada
     * (Riesgo 3: nunca N+1).
     *
     * <p>Filtra también por fecha y no solo por estado: si el proceso que marca
     * los vencidos no ha corrido —la instancia de Railway estaba dormida—, un
     * lote vencido ayer no debe seguir sumando. {@code >= hoy} y no {@code >}
     * porque un lote que vence hoy todavía cuenta; deja de contar mañana (D2).
     */
    @Query("""
        SELECT l.insumo.id, COALESCE(SUM(l.cantidadRestante), 0)
        FROM Lote l
        WHERE l.empresa.id = :empresaId
          AND l.estado = com.traza.backend.entity.EstadoLote.VIGENTE
          AND (l.fechaVencimiento IS NULL OR l.fechaVencimiento >= :hoy)
        GROUP BY l.insumo.id
    """)
    List<Object[]> stockPorInsumo(@Param("empresaId") Long empresaId, @Param("hoy") LocalDate hoy);

    /** Lotes que cuentan para el stock, en orden FEFO: antes lo que vence antes. */
    @Query("""
        SELECT l FROM Lote l JOIN FETCH l.insumo
        WHERE l.insumo.id = :insumoId
          AND l.estado = com.traza.backend.entity.EstadoLote.VIGENTE
          AND (l.fechaVencimiento IS NULL OR l.fechaVencimiento >= :hoy)
        ORDER BY CASE WHEN l.fechaVencimiento IS NULL THEN 1 ELSE 0 END ASC,
                 l.fechaVencimiento ASC,
                 l.fechaRegistro ASC,
                 l.id ASC
    """)
    List<Lote> vigentesParaConsumo(@Param("insumoId") Long insumoId, @Param("hoy") LocalDate hoy);

    /** Los que ya pasaron de fecha pero siguen marcados VIGENTE: los cierra cerrarVencidos(). */
    @Query("""
        SELECT l FROM Lote l JOIN FETCH l.insumo
        WHERE l.estado = com.traza.backend.entity.EstadoLote.VIGENTE
          AND l.fechaVencimiento IS NOT NULL
          AND l.fechaVencimiento < :hoy
    """)
    List<Lote> vencidosSinCerrar(@Param("hoy") LocalDate hoy);

    /** Próximos vencimientos de la empresa: alimenta "Vence primero" de Inicio. */
    @Query("""
        SELECT l FROM Lote l JOIN FETCH l.insumo
        WHERE l.empresa.id = :empresaId
          AND l.estado = com.traza.backend.entity.EstadoLote.VIGENTE
          AND l.fechaVencimiento IS NOT NULL
        ORDER BY l.fechaVencimiento ASC, l.id ASC
    """)
    List<Lote> porVencer(@Param("empresaId") Long empresaId);

    /** Lotes cerrados dentro de una ventana: base de D24 (sobrecompra) y D25 (pérdidas). */
    @Query("""
        SELECT l FROM Lote l JOIN FETCH l.insumo
        WHERE l.empresa.id = :empresaId
          AND l.fechaCierre IS NOT NULL
          AND l.fechaCierre >= :desde AND l.fechaCierre < :hasta
    """)
    List<Lote> cerradosEntre(@Param("empresaId") Long empresaId,
                             @Param("desde") LocalDateTime desde,
                             @Param("hasta") LocalDateTime hasta);

    /** Los que entran en la ventana de aviso: el proceso diario les crea la alerta (D18). */
    @Query("""
        SELECT l FROM Lote l JOIN FETCH l.insumo
        WHERE l.empresa.id = :empresaId
          AND l.estado = com.traza.backend.entity.EstadoLote.VIGENTE
          AND l.fechaVencimiento IS NOT NULL
          AND l.fechaVencimiento >= :hoy AND l.fechaVencimiento <= :hasta
        ORDER BY l.fechaVencimiento ASC
    """)
    List<Lote> vigentesQueVencenHasta(@Param("empresaId") Long empresaId,
                                      @Param("hoy") LocalDate hoy,
                                      @Param("hasta") LocalDate hasta);

    /** Todos los lotes de la empresa: vida útil y compra típica de D24. */
    @EntityGraph(attributePaths = {"insumo"})
    List<Lote> findByEmpresaId(Long empresaId);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);

    long countByEmpresaId(Long empresaId);
}
