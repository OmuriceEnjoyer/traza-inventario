package com.traza.backend.repository;

import com.traza.backend.entity.Movimiento;
import com.traza.backend.entity.TipoMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    Optional<Movimiento> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Movimiento> findByEmpresaIdOrderByFechaDesc(Long empresaId);

    boolean existsByLoteId(Long loteId);

    /** Movimientos de un tipo en una ventana: la base de D23 (consumo) y D25 (mermas). */
    List<Movimiento> findByEmpresaIdAndTipoAndFechaBetween(
            Long empresaId, TipoMovimiento tipo, LocalDateTime desde, LocalDateTime hasta);

    List<Movimiento> findByEmpresaIdAndTipoInAndFechaBetween(
            Long empresaId, List<TipoMovimiento> tipos, LocalDateTime desde, LocalDateTime hasta);

    /** Primer movimiento de cada insumo: fija los dias observados de D23. */
    @Query("""
        SELECT m.insumo.id, MIN(m.fecha)
        FROM Movimiento m
        WHERE m.empresa.id = :empresaId
        GROUP BY m.insumo.id
    """)
    List<Object[]> primerMovimientoPorInsumo(@Param("empresaId") Long empresaId);
}
