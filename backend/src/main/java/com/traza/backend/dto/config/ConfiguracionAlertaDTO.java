package com.traza.backend.dto.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

/** El panel "Cómo te avisamos". */
public final class ConfiguracionAlertaDTO {

    private ConfiguracionAlertaDTO() {
    }

    @Data
    public static class Request {

        private boolean avisoEnApp;

        /** La hora del resumen diario, no la de generación de alertas (D18). */
        @NotNull(message = "La hora del resumen es obligatoria")
        private LocalTime horaResumenDiario;

        @Email(message = "El correo no tiene un formato válido")
        private String correoResumen;

        @NotNull(message = "El umbral de stock bajo es obligatorio")
        @DecimalMin(value = "0.01", message = "El umbral debe ser mayor a 0")
        @DecimalMax(value = "9.99", message = "El umbral es demasiado alto")
        private BigDecimal umbralStockBajo;

        @NotNull(message = "El umbral de queda poco es obligatorio")
        @DecimalMin(value = "0.01", message = "El umbral debe ser mayor a 0")
        @DecimalMax(value = "9.99", message = "El umbral es demasiado alto")
        private BigDecimal umbralQuedaPoco;

        @Min(value = 1, message = "Hay que avisar con al menos 1 día de antelación")
        @Max(value = 90, message = "Avisar con más de 90 días no le sirve a nadie")
        private int diasAvisoVencimiento;
    }

    @Builder
    public record Response(boolean avisoEnApp,
                           LocalTime horaResumenDiario,
                           String correoResumen,
                           BigDecimal umbralStockBajo,
                           BigDecimal umbralQuedaPoco,
                           int diasAvisoVencimiento) {
    }
}
