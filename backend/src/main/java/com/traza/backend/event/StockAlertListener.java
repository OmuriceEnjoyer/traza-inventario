package com.traza.backend.event;

import com.traza.backend.domain.StockCalculator;
import com.traza.backend.entity.Insumo;
import com.traza.backend.service.AlertaService;
import com.traza.backend.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

/**
 * Tercer disparo de D18: cada movimiento revisa si el insumo cruzó su mínimo.
 *
 * <p>Dos cosas que no son como en EasyMype, y las dos a propósito:
 *
 * <ul>
 *   <li><strong>No es {@code @Async}.</strong> Corre antes del commit, en la
 *       misma transacción que el movimiento. Con {@code @Async} la alerta podía
 *       aparecer mucho después —o no aparecer, si la transacción se deshacía— y
 *       ninguna prueba podía afirmar nada sin dormir.</li>
 *   <li><strong>Solo toca alertas de stock bajo.</strong> Cerrar las de
 *       vencimiento y los lotes es cosa de {@code MovimientoService} y
 *       {@code LoteService}, que lo hacen con una única marca de tiempo
 *       compartida con el movimiento (D14, D15). Repartir esa responsabilidad
 *       entre un servicio y un listener rompería justamente esa garantía.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class StockAlertListener {

    private final StockService stockService;
    private final AlertaService alertaService;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void alCambiarElStock(StockChangedEvent evento) {
        Insumo insumo = evento.insumo();
        BigDecimal stock = stockService.stockDe(insumo);

        if (StockCalculator.estaBajoElMinimo(stock, insumo.getMinimo())) {
            if (alertaService.crearStockBajo(insumo, stock) != null) {
                log.info("Alerta de stock bajo para el insumo id={} ({} de mínimo {})",
                        insumo.getId(), stock, insumo.getMinimo());
            }
        } else {
            alertaService.resolverStockBajoSiRepuesto(insumo, stock, evento.ahora());
        }
    }
}
