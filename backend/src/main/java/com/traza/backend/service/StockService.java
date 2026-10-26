package com.traza.backend.service;

import com.traza.backend.domain.StockCalculator;
import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import com.traza.backend.entity.EstadoStock;
import com.traza.backend.entity.Insumo;
import com.traza.backend.repository.ConfiguracionAlertaEmpresaRepository;
import com.traza.backend.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * El stock derivado: nadie lo escribe, sale de sumar los lotes vigentes.
 *
 * <p>Siempre en una consulta agregada para toda la empresa, nunca insumo por
 * insumo (Riesgo 3 del plan: con 40 insumos serían 40 consultas por pantalla).
 */
@Service
@RequiredArgsConstructor
public class StockService {

    private final LoteRepository loteRepository;
    private final ConfiguracionAlertaEmpresaRepository configuracionRepository;
    private final Clock clock;

    /** El stock de todos los insumos de la empresa, de un golpe. */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> stockPorInsumo(Long empresaId) {
        LocalDate hoy = LocalDate.now(clock);
        Map<Long, BigDecimal> stock = new HashMap<>();
        for (Object[] fila : loteRepository.stockPorInsumo(empresaId, hoy)) {
            stock.put((Long) fila[0], (BigDecimal) fila[1]);
        }
        return stock;
    }

    @Transactional(readOnly = true)
    public BigDecimal stockDe(Insumo insumo) {
        return stockPorInsumo(insumo.getEmpresa().getId())
                .getOrDefault(insumo.getId(), BigDecimal.ZERO);
    }

    /** Los umbrales son por restaurante (D1); si aún no tiene fila, los de fábrica. */
    @Transactional(readOnly = true)
    public ConfiguracionAlertaEmpresa configuracionDe(Long empresaId) {
        return configuracionRepository.findByEmpresaId(empresaId)
                .orElseGet(() -> ConfiguracionAlertaEmpresa.builder().build());
    }

    @Transactional(readOnly = true)
    public EstadoStock estadoDe(Insumo insumo, BigDecimal stock) {
        ConfiguracionAlertaEmpresa config = configuracionDe(insumo.getEmpresa().getId());
        return StockCalculator.calcularEstado(
                stock, insumo.getMinimo(),
                config.getUmbralStockBajo(), config.getUmbralQuedaPoco());
    }

    /**
     * Los insumos que entran a la lista de compras y al contador "Por comprar":
     * los que están bajo el mínimo (D13), que no es lo mismo que los rojos (D1).
     */
    @Transactional(readOnly = true)
    public List<Insumo> bajoElMinimo(List<Insumo> insumos, Map<Long, BigDecimal> stock) {
        return insumos.stream()
                .filter(i -> StockCalculator.estaBajoElMinimo(
                        stock.getOrDefault(i.getId(), BigDecimal.ZERO), i.getMinimo()))
                .toList();
    }
}
