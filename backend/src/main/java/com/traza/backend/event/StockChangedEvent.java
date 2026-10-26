package com.traza.backend.event;

import com.traza.backend.entity.Producto;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;

@Getter
public class StockChangedEvent extends ApplicationEvent {
    private final Producto producto;
    private final BigDecimal delta; // negativo si bajó, positivo si subió

    public StockChangedEvent(Object source, Producto producto, BigDecimal delta) {
        super(source);
        this.producto = producto;
        this.delta = delta;
    }
}
