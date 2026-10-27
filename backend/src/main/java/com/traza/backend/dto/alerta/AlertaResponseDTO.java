package com.traza.backend.dto.alerta;

import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.TipoAlerta;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @param acciones los botones que la tarjeta debe ofrecer: "YA_LA_USE",
 *                 "SE_MALOGRO" o "AGREGAR_A_COMPRAS", que solo navega (D20)
 */
@Builder
public record AlertaResponseDTO(Long id,
                                TipoAlerta tipo,
                                EstadoAlerta estado,
                                String mensaje,
                                boolean leida,
                                Long insumoId,
                                String insumoNombre,
                                Long loteId,
                                String loteCodigo,
                                BigDecimal cantidad,
                                String unidad,
                                LocalDate fechaVencimiento,
                                String etiqueta,
                                String nivel,
                                LocalDateTime createdAt,
                                LocalDateTime fechaResolucion,
                                List<String> acciones) {
}
