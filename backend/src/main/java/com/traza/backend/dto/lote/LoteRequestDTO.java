package com.traza.backend.dto.lote;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoteRequestDTO {

    @NotNull(message = "El insumo es obligatorio")
    private Long insumoId;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;

    /** Nulo en los no perecibles. */
    private LocalDate fechaVencimiento;

    @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
    private BigDecimal costoTotal;

    /** Por defecto hoy; editable (E7 #1). */
    private LocalDate fechaRegistro;
}
