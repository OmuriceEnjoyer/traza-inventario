package com.traza.backend.service;

import com.traza.backend.dto.config.ConfiguracionAlertaRequestDTO;
import com.traza.backend.dto.config.ConfiguracionAlertaResponseDTO;
import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import com.traza.backend.entity.Usuario;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.ConfiguracionAlertaEmpresaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConfiguracionAlertaService {

    private final ConfiguracionAlertaEmpresaRepository configRepository;

    @Transactional(readOnly = true)
    public List<ConfiguracionAlertaResponseDTO> getAll(Usuario usuario) {
        return configRepository.findByEmpresaId(usuario.getEmpresa().getId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConfiguracionAlertaResponseDTO addEmail(ConfiguracionAlertaRequestDTO request, Usuario usuario) {
        ConfiguracionAlertaEmpresa config = ConfiguracionAlertaEmpresa.builder()
                .email(request.getEmail())
                .recibeAlertas(request.isRecibeAlertas())
                .empresa(usuario.getEmpresa())
                .build();
        return mapToResponse(configRepository.save(config));
    }

    @Transactional
    public ConfiguracionAlertaResponseDTO updateEmail(Long id, ConfiguracionAlertaRequestDTO request, Usuario usuario) {
        ConfiguracionAlertaEmpresa config = getConfigOrThrow(id, usuario.getEmpresa().getId());
        config.setEmail(request.getEmail());
        config.setRecibeAlertas(request.isRecibeAlertas());
        return mapToResponse(configRepository.save(config));
    }

    @Transactional
    public void removeEmail(Long id, Usuario usuario) {
        ConfiguracionAlertaEmpresa config = getConfigOrThrow(id, usuario.getEmpresa().getId());
        configRepository.delete(config);
    }

    private ConfiguracionAlertaEmpresa getConfigOrThrow(Long id, Long empresaId) {
        return configRepository.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Configuración de alerta no encontrada"));
    }

    private ConfiguracionAlertaResponseDTO mapToResponse(ConfiguracionAlertaEmpresa c) {
        return ConfiguracionAlertaResponseDTO.builder()
                .id(c.getId())
                .email(c.getEmail())
                .recibeAlertas(c.isRecibeAlertas())
                .build();
    }
}
