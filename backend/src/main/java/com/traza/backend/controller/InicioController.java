package com.traza.backend.controller;

import com.traza.backend.dto.inicio.InicioResponseDTO;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.InicioService;
import com.traza.backend.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Lo que vence primero, de un vistazo". */
@RestController
@RequestMapping("/api/v1/inicio")
@RequiredArgsConstructor
public class InicioController {

    private final InicioService inicioService;
    private final StockService stockService;
    private final TrazaMapper mapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<InicioResponseDTO> inicio(@AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        InicioService.Inicio inicio = inicioService.generar(empresaId);
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();

        return ResponseEntity.ok(InicioResponseDTO.builder()
                .fecha(inicio.fecha())
                .vencenEstaSemana(inicio.vencenEstaSemana())
                .porComprar(inicio.porComprar())
                .agotados(inicio.agotados())
                .todoBien(inicio.todoBien())
                .vencePrimero(mapper.aLotes(inicio.vencePrimero(), diasAviso))
                .totalPorVencer(inicio.totalPorVencer())
                .build());
    }
}
