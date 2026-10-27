package com.traza.backend.dto.alerta;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;

/** "Ya la usé" / "Se malogró". Sin cantidad se toma todo lo que queda del lote. */
@Data
public class AccionAlertaRequestDTO {

    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;
}
