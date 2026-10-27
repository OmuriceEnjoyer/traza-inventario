package com.traza.backend.event;

import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Usuario;

import java.time.LocalDateTime;

/**
 * El stock de un insumo cambió.
 *
 * <p>Lleva la <strong>marca de tiempo de la operación</strong> que lo disparó,
 * no se deja que el listener pida una nueva: así todo lo que escriba usa la
 * misma hora que el movimiento que lo provocó (D14).
 */
public record StockChangedEvent(Insumo insumo, Usuario usuario, LocalDateTime ahora) {
}
