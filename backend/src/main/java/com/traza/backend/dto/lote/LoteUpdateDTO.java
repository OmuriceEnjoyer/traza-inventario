package com.traza.backend.dto.lote;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** E7 #1: corregir lo que se registró mal. Todos los campos son opcionales. */
@Data
public class LoteUpdateDTO {

    @DecimalMin(value = "0.000", message = "La cantidad no puede ser negativa")
    private BigDecimal cantidadRestante;

    private LocalDate fechaVencimiento;

    @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
    private BigDecimal costoTotal;
}
