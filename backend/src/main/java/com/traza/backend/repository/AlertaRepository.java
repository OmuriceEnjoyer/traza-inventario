package com.traza.backend.repository;

import com.traza.backend.entity.Alerta;
import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.TipoAlerta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    /**
     * Trae ya cargado lo que el mapper necesita. Las relaciones son LAZY y el
     * DTO se arma en el controlador, fuera de la transaccion: sin esto salta
     * LazyInitializationException (open-in-view esta desactivado a proposito).
     */
    @EntityGraph(attributePaths = {"insumo", "lote", "lote.insumo"})
    Optional<Alerta> findByIdAndEmpresaId(Long id, Long empresaId);

    @EntityGraph(attributePaths = {"insumo", "lote", "lote.insumo"})
    List<Alerta> findByEmpresaIdAndEstadoOrderByCreatedAtDesc(Long empresaId, EstadoAlerta estado);

    @EntityGraph(attributePaths = {"insumo", "lote", "lote.insumo"})
    List<Alerta> findByEmpresaIdOrderByCreatedAtDesc(Long empresaId);

    /** Anti-duplicado: no se crea otra alerta del mismo tipo si ya hay una activa. */
    boolean existsByLoteIdAndTipoAndEstado(Long loteId, TipoAlerta tipo, EstadoAlerta estado);

    boolean existsByInsumoIdAndTipoAndEstado(Long insumoId, TipoAlerta tipo, EstadoAlerta estado);

    List<Alerta> findByLoteIdAndEstado(Long loteId, EstadoAlerta estado);

    List<Alerta> findByInsumoIdAndTipoAndEstado(Long insumoId, TipoAlerta tipo, EstadoAlerta estado);

    /** Todas las pendientes de un insumo, del tipo que sean: para darlo de baja (D42). */
    List<Alerta> findByInsumoIdAndEstado(Long insumoId, EstadoAlerta estado);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);

    long countByEmpresaId(Long empresaId);

    /** Todas las de un lote, en cualquier estado: para reabrir lo que se deshizo. */
    List<Alerta> findByLoteId(Long loteId);
}
