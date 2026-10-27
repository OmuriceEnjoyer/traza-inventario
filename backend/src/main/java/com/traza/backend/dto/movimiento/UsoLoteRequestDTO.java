package com.traza.backend.dto.movimiento;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UsoLoteRequestDTO {

    @NotNull(message = "El lote es obligatorio")
    private Long loteId;

    /** Sin cantidad se usa todo lo que queda del lote. */
    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;

    private Long alertaId;
}
