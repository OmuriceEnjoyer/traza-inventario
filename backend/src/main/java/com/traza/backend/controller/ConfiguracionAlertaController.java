package com.traza.backend.controller;

import com.traza.backend.dto.config.ConfiguracionAlertaRequestDTO;
import com.traza.backend.dto.config.ConfiguracionAlertaResponseDTO;
import com.traza.backend.entity.Usuario;
import com.traza.backend.service.ConfiguracionAlertaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alertas-config")
@RequiredArgsConstructor
public class ConfiguracionAlertaController {

    private final ConfiguracionAlertaService configService;

    @GetMapping
    public List<ConfiguracionAlertaResponseDTO> getAll(@AuthenticationPrincipal Usuario usuario) {
        return configService.getAll(usuario);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConfiguracionAlertaResponseDTO addEmail(@Valid @RequestBody ConfiguracionAlertaRequestDTO request,
                                                   @AuthenticationPrincipal Usuario usuario) {
        return configService.addEmail(request, usuario);
    }

    @PutMapping("/{id}")
    public ConfiguracionAlertaResponseDTO updateEmail(@PathVariable Long id,
                                                      @Valid @RequestBody ConfiguracionAlertaRequestDTO request,
                                                      @AuthenticationPrincipal Usuario usuario) {
        return configService.updateEmail(id, request, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeEmail(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        configService.removeEmail(id, usuario);
    }
}
