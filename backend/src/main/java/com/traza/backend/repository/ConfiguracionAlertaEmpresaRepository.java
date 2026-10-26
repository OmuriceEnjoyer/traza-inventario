package com.traza.backend.repository;

import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConfiguracionAlertaEmpresaRepository extends JpaRepository<ConfiguracionAlertaEmpresa, Long> {
    List<ConfiguracionAlertaEmpresa> findByEmpresaIdAndRecibeAlertasTrue(Long empresaId);

    List<ConfiguracionAlertaEmpresa> findByEmpresaId(Long empresaId);

    Optional<ConfiguracionAlertaEmpresa> findByIdAndEmpresaId(Long id, Long empresaId);
}
