package com.traza.backend.repository;

import com.traza.backend.entity.CambioRegistro;
import com.traza.backend.entity.TipoEntidad;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface CambioRegistroRepository extends JpaRepository<CambioRegistro, Long> {

    @EntityGraph(attributePaths = {"usuario"})
    List<CambioRegistro> findByEmpresaIdOrderByFechaDesc(Long empresaId);

    @EntityGraph(attributePaths = {"usuario"})
    List<CambioRegistro> findByEmpresaIdAndTipoEntidadAndEntidadIdOrderByFechaDesc(
            Long empresaId, TipoEntidad tipoEntidad, Long entidadId);

    @EntityGraph(attributePaths = {"usuario"})
    List<CambioRegistro> findByEmpresaIdAndTipoEntidadAndEntidadIdInOrderByFechaDesc(
            Long empresaId, TipoEntidad tipoEntidad, Collection<Long> entidadIds);

    List<CambioRegistro> findByEmpresaIdAndFechaBetweenOrderByFechaDesc(
            Long empresaId, LocalDateTime desde, LocalDateTime hasta);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);
}
