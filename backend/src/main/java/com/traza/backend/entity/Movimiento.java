package com.traza.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Compra (+), uso (−), merma (−) o ajuste. Alimenta el historial y los cálculos
 * de Compras.
 *
 * <p>Un USO puede repartirse entre varios lotes (FEFO): en ese caso se graba un
 * movimiento por cada lote afectado.
 */
@Entity
@Table(name = "movimientos", indexes = {
        @Index(name = "idx_movimiento_empresa_fecha", columnList = "empresa_id, fecha"),
        @Index(name = "idx_movimiento_insumo_fecha", columnList = "insumo_id, fecha")
})
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    /** Nulo solo si el movimiento no se pudo atribuir a un lote concreto. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private Lote lote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimiento tipo;

    /** Siempre positiva; el signo lo da el tipo (D19). */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    /** cantidad × costoUnitario(lote), congelado en el momento. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorizado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /**
     * Si el movimiento nació de tocar el botón de una alerta. Sirve para
     * trazabilidad y para cerrar la alerta correcta; no interviene en ningún
     * cálculo de Compras.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alerta_origen_id")
    private Alerta alertaOrigen;

    /** La asigna el servicio desde el Clock, nunca @CreationTimestamp. */
    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(length = 200)
    private String nota;

    /**
     * Deshecho desde el aviso de "Deshacer".
     *
     * <p>No se borra el movimiento: queda, marcado, y con un ajuste
     * compensatorio al lado. Borrarlo dejaría el historial mintiendo —"esto
     * nunca pasó"— y es justo lo que E7 #3 pide poder ver.
     *
     * <p>Lo que sí cambia es quién lo cuenta: "Lo que se botó" (D25) y "Cuánto
     * te dura" (D23) suman solo los que no están revertidos, o una merma
     * deshecha seguiría figurando como pérdida.
     */
    @Column(nullable = false)
    @ColumnDefault("false")
    @Builder.Default
    private boolean revertido = false;

    /** El ajuste que lo deshizo, para poder seguir el rastro en los dos sentidos. */
    @Column(name = "movimiento_reversion_id")
    private Long movimientoReversionId;
}
