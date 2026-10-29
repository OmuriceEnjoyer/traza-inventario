package com.traza.backend.repository;

import com.traza.backend.entity.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    /** La defensa multi-tenant: nunca se busca por id a secas. */
    Optional<Insumo> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Insumo> findByEmpresaIdAndActivoTrueOrderByNombreAsc(Long empresaId);

    List<Insumo> findByEmpresaIdOrderByNombreAsc(Long empresaId);

    boolean existsByCodigoAndEmpresaId(String codigo, Long empresaId);

    long countByEmpresaIdAndActivoTrue(Long empresaId);

    /** Buscador de la pantalla Stock: por nombre y tambien por codigo (E7 #2). */
    @Query("""
        SELECT i FROM Insumo i
        WHERE i.empresa.id = :empresaId
          AND i.activo = true
          AND (LOWER(i.nombre) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(i.codigo) LIKE LOWER(CONCAT('%', :texto, '%')))
        ORDER BY i.nombre ASC
    """)
    List<Insumo> buscar(@Param("empresaId") Long empresaId, @Param("texto") String texto);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);
}
