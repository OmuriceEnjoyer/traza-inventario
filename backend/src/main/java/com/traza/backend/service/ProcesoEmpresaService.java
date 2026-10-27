package com.traza.backend.service;

import com.traza.backend.domain.StockCalculator;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Lote;
import com.traza.backend.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * El trabajo del proceso diario para <strong>una</strong> empresa.
 *
 * <p>Vive en su propia clase a propósito: {@code REQUIRES_NEW} solo surte
 * efecto si la llamada pasa por el proxy de Spring, y una llamada interna
 * ({@code this.procesar(...)}) lo esquivaría sin avisar. Así cada restaurante
 * va de verdad en su propia transacción y el fallo de uno no arrastra a los
 * demás.
 */
@Service
@RequiredArgsConstructor
public class ProcesoEmpresaService {

    private final LoteRepository loteRepository;
    private final InsumoService insumoService;
    private final StockService stockService;
    private final AlertaService alertaService;
    private final Clock clock;

    /** @return cuántas alertas se crearon */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int procesar(Long empresaId, LocalDate hoy) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();
        int creadas = 0;

        // Lo que vence dentro de la ventana de aviso.
        List<Lote> porVencer = loteRepository.vigentesQueVencenHasta(
                empresaId, hoy, hoy.plusDays(diasAviso));
        for (Lote lote : porVencer) {
            if (alertaService.crearVencePronto(lote, diasAviso, hoy) != null) {
                creadas++;
            }
        }

        // Lo que está bajo el mínimo, y lo que ya se repuso.
        Map<Long, BigDecimal> stock = stockService.stockPorInsumo(empresaId);
        for (Insumo insumo : insumoService.activosDe(empresaId)) {
            BigDecimal hay = stock.getOrDefault(insumo.getId(), BigDecimal.ZERO);
            if (StockCalculator.estaBajoElMinimo(hay, insumo.getMinimo())) {
                if (alertaService.crearStockBajo(insumo, hay) != null) {
                    creadas++;
                }
            } else {
                alertaService.resolverStockBajoSiRepuesto(insumo, hay, ahora);
            }
        }
        return creadas;
    }
}
