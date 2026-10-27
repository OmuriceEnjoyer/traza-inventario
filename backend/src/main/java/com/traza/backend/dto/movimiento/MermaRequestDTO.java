package com.traza.backend.dto.movimiento;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MermaRequestDTO {

    @NotNull(message = "El lote es obligatorio")
    private Long loteId;

    /** Sin cantidad se bota todo lo que queda del lote. */
    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;

    @Size(max = 200, message = "El motivo no puede superar los 200 caracteres")
    private String motivo;

    private Long alertaId;
}
