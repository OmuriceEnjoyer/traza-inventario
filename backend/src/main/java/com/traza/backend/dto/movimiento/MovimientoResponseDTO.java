package com.traza.backend.dto.movimiento;

import com.traza.backend.entity.TipoMovimiento;
import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
public record MovimientoResponseDTO(Long id,
                                    TipoMovimiento tipo,
                                    /** "Compra", "Uso", "Se malogró". */
                                    String tipoEtiqueta,
                                    boolean esEntrada,
                                    Long insumoId,
                                    String insumoNombre,
                                    Unidad unidad,
                                    Long loteId,
                                    String loteCodigo,
                                    BigDecimal cantidad,
                                    /** Ya pluralizada y con signo: "+ 5 baldes", "− 2 kg". */
                                    String cantidadEtiqueta,
                                    BigDecimal valorizado,
                                    String usuario,
                                    Long alertaOrigenId,
                                    LocalDateTime fecha,
                                    String nota) {
}
