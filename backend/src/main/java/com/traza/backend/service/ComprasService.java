package com.traza.backend.service;

import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Lote;
import com.traza.backend.entity.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * "Marcar como comprado": convierte los ítems tildados de la lista en lotes de
 * verdad, de un golpe.
 *
 * <p>Reusa {@link LoteService#registrarCompra}, así que cada ítem queda con su
 * movimiento de compra, su código correlativo, su alerta de vencimiento si
 * entra en la ventana (D18) y la de stock bajo resuelta si ya se repuso.
 */
@Service
@RequiredArgsConstructor
public class ComprasService {

    private final InsumoService insumoService;
    private final LoteService loteService;

    @Transactional
    public List<Lote> marcarComprado(List<ItemComprado> items, Usuario usuario) {
        List<Lote> creados = new ArrayList<>();
        for (ItemComprado item : items) {
            Insumo insumo = insumoService.obtener(item.insumoId(), usuario.getEmpresa().getId());
            creados.add(loteService.registrarCompra(
                    insumo, item.cantidad(), item.fechaVencimiento(),
                    item.costoTotal(), null, usuario));
        }
        return creados;
    }

    public record ItemComprado(Long insumoId,
                               BigDecimal cantidad,
                               LocalDate fechaVencimiento,
                               BigDecimal costoTotal) {
    }
}
