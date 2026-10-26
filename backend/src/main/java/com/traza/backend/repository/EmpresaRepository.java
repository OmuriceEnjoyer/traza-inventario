package com.traza.backend.repository;

import com.traza.backend.entity.Empresa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    boolean existsByRuc(String ruc);

    /**
     * Bloquea la fila de la empresa para tomar el siguiente codigo correlativo
     * sin que dos altas simultaneas se pisen. La unique constraint
     * (empresa_id, codigo) queda como red por si acaso.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Empresa e WHERE e.id = :id")
    Optional<Empresa> findByIdParaCodigo(@Param("id") Long id);
}
