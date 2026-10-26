package com.traza.backend.repository;

import com.traza.backend.entity.Alerta;
import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.TipoAlerta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    Optional<Alerta> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Alerta> findByEmpresaIdAndEstadoOrderByCreatedAtDesc(Long empresaId, EstadoAlerta estado);

    List<Alerta> findByEmpresaIdOrderByCreatedAtDesc(Long empresaId);

    /** Anti-duplicado: no se crea otra alerta del mismo tipo si ya hay una activa. */
    boolean existsByLoteIdAndTipoAndEstado(Long loteId, TipoAlerta tipo, EstadoAlerta estado);

    boolean existsByInsumoIdAndTipoAndEstado(Long insumoId, TipoAlerta tipo, EstadoAlerta estado);

    List<Alerta> findByLoteIdAndEstado(Long loteId, EstadoAlerta estado);

    List<Alerta> findByInsumoIdAndTipoAndEstado(Long insumoId, TipoAlerta tipo, EstadoAlerta estado);
}
