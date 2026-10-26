package com.traza.backend.service;

import com.traza.backend.domain.StockCalculator;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Unidad;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * "Qué comprar para volver a tu mínimo".
 *
 * <p>La lista se <strong>deriva</strong> de estar bajo el mínimo (D20): no hay
 * nada que marcar insumo por insumo. Un endpoint para "agregar a la lista"
 * habría creado un segundo estado que mantener sincronizado con el primero sin
 * aportarle nada al usuario.
 */
@Service
@RequiredArgsConstructor
public class ListaComprasService {

    private final InsumoService insumoService;
    private final StockService stockService;

    @Transactional(readOnly = true)
    public List<ItemCompra> listaDe(Long empresaId) {
        List<Insumo> activos = insumoService.activosDe(empresaId);
        Map<Long, BigDecimal> stock = stockService.stockPorInsumo(empresaId);

        return activos.stream()
                .map(insumo -> {
                    BigDecimal hay = stock.getOrDefault(insumo.getId(), BigDecimal.ZERO);
                    return new ItemCompra(
                            insumo.getId(),
                            insumo.getCodigo(),
                            insumo.getNombre(),
                            insumo.getUnidad(),
                            hay,
                            insumo.getMinimo(),
                            StockCalculator.cantidadParaLlegarAlMinimo(hay, insumo.getMinimo()));
                })
                .filter(item -> item.comprar().signum() > 0)
                .sorted(Comparator.comparing(ItemCompra::nombre))
                .toList();
    }

    /** @param comprar lo que falta para el mínimo: la cantidad que sugiere la lista */
    public record ItemCompra(Long insumoId,
                             String codigo,
                             String nombre,
                             Unidad unidad,
                             BigDecimal hay,
                             BigDecimal minimo,
                             BigDecimal comprar) {
    }
}
