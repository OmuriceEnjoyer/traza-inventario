package com.traza.backend.repository;

import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConfiguracionAlertaEmpresaRepository
        extends JpaRepository<ConfiguracionAlertaEmpresa, Long> {

    /** Una sola fila por empresa. */
    Optional<ConfiguracionAlertaEmpresa> findByEmpresaId(Long empresaId);
}
