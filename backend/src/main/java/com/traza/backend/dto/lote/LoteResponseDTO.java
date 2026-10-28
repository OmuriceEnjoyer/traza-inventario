package com.traza.backend.dto.lote;

import com.traza.backend.entity.EstadoLote;
import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record LoteResponseDTO(Long id,
                              String codigo,
                              Long insumoId,
                              String insumoNombre,
                              Unidad unidad,
                              BigDecimal cantidadInicial,
                              BigDecimal cantidadRestante,
                              /** Ya pluralizada: "5 baldes", "1 balde". */
                              String cantidadEtiqueta,
                              LocalDate fechaVencimiento,
                              LocalDate fechaRegistro,
                              Long diasParaVencer,
                              String etiqueta,
                              String nivel,
                              EstadoLote estado,
                              BigDecimal costoTotal) {
}
