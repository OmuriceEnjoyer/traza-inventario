package com.traza.backend.dto.movimiento;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UsoRequestDTO {

    @NotNull(message = "El insumo es obligatorio")
    private Long insumoId;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;

    /** Si el uso nace de tocar el botón de una alerta. */
    private Long alertaId;
}
