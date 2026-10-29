package com.traza.backend.repository;

import com.traza.backend.entity.Movimiento;
import com.traza.backend.entity.TipoMovimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario", "alertaOrigen"})
    Optional<Movimiento> findByIdAndEmpresaId(Long id, Long empresaId);

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario", "alertaOrigen"})
    List<Movimiento> findByEmpresaIdOrderByFechaDesc(Long empresaId);

    boolean existsByLoteId(Long loteId);

    /** Un lote solo se puede borrar si no tiene mas que su propia COMPRA. */
    boolean existsByLoteIdAndTipoNot(Long loteId, TipoMovimiento tipo);

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario", "alertaOrigen"})
    List<Movimiento> findTop20ByInsumoIdOrderByFechaDesc(Long insumoId);

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario", "alertaOrigen"})
    List<Movimiento> findByEmpresaIdAndInsumoIdOrderByFechaDesc(Long empresaId, Long insumoId);

    /**
     * Movimientos de un tipo en una ventana: la base de D23 (consumo) y D25
     * (mermas). <strong>Sin los revertidos</strong>: lo que se deshizo no
     * cuenta como consumo ni como pérdida.
     */
    @EntityGraph(attributePaths = {"insumo", "lote"})
    List<Movimiento> findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(
            Long empresaId, TipoMovimiento tipo, LocalDateTime desde, LocalDateTime hasta);

    List<Movimiento> findByEmpresaIdAndTipoInAndFechaBetween(
            Long empresaId, List<TipoMovimiento> tipos, LocalDateTime desde, LocalDateTime hasta);

    /** Los mas usados primero: columna 1 de la pantalla de 3 toques. */
    @Query("""
        SELECT m.insumo.id, COUNT(m)
        FROM Movimiento m
        WHERE m.empresa.id = :empresaId AND m.fecha >= :desde
        GROUP BY m.insumo.id
        ORDER BY COUNT(m) DESC
    """)
    List<Object[]> masUsadosDesde(@Param("empresaId") Long empresaId,
                                  @Param("desde") LocalDateTime desde);

    /** Las cantidades de compra mas repetidas: columna 2 de esa misma pantalla. */
    @Query("""
        SELECT m.cantidad, COUNT(m)
        FROM Movimiento m
        WHERE m.insumo.id = :insumoId
          AND m.tipo = com.traza.backend.entity.TipoMovimiento.COMPRA
        GROUP BY m.cantidad
        ORDER BY COUNT(m) DESC, m.cantidad ASC
    """)
    List<Object[]> cantidadesDeCompraFrecuentes(@Param("insumoId") Long insumoId);

    /**
     * Las cantidades de uso mas repetidas. Son otras que las de compra: se
     * compran 5 baldes de una vez y se usa uno por dia, asi que ofrecer las de
     * compra en la pantalla de "- Use" obligaria a teclear siempre.
     */
    @Query("""
        SELECT m.cantidad, COUNT(m)
        FROM Movimiento m
        WHERE m.insumo.id = :insumoId
          AND m.tipo = com.traza.backend.entity.TipoMovimiento.USO
        GROUP BY m.cantidad
        ORDER BY COUNT(m) DESC, m.cantidad ASC
    """)
    List<Object[]> cantidadesDeUsoFrecuentes(@Param("insumoId") Long insumoId);

    /** Primer movimiento de cada insumo: fija los dias observados de D23. */
    @Query("""
        SELECT m.insumo.id, MIN(m.fecha)
        FROM Movimiento m
        WHERE m.empresa.id = :empresaId
        GROUP BY m.insumo.id
    """)
    List<Object[]> primerMovimientoPorInsumo(@Param("empresaId") Long empresaId);

    List<Movimiento> findByLoteIdAndTipo(Long loteId, TipoMovimiento tipo);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);

    long countByEmpresaId(Long empresaId);
}
