package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Aviso de que algo vence o se está acabando. Cuelga siempre de un insumo y,
 * en las de vencimiento, también de un lote.
 */
@Entity
@Table(name = "alertas", indexes = {
        @Index(name = "idx_alerta_empresa_estado", columnList = "empresa_id, estado"),
        @Index(name = "idx_alerta_lote", columnList = "lote_id")
})
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    /** Presente en VENCE_PRONTO y VENCIDO; nulo en STOCK_BAJO. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private Lote lote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoAlerta tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private EstadoAlerta estado = EstadoAlerta.ACTIVA;

    /** Texto ya armado en español: "Vence mañana: Salsa de ají · 5 baldes · úsala primero". */
    @Column(nullable = false, length = 300)
    private String mensaje;

    @Column(nullable = false)
    @Builder.Default
    private boolean leida = false;

    @Column(name = "fecha_leida")
    private LocalDateTime fechaLeida;

    /** La asigna el servicio desde el Clock: participa en los cálculos. */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Al resolver, lleva la misma marca de tiempo que su movimiento (D14). */
    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_resolucion_id")
    private Usuario usuarioResolucion;

    public boolean estaActiva() {
        return estado.esActiva();
    }

    public void marcarComoLeida(LocalDateTime ahora) {
        this.leida = true;
        this.fechaLeida = ahora;
    }

    /** Cierra la alerta con su resultado. La marca de tiempo la da el servicio. */
    public void resolver(EstadoAlerta resultado, Usuario usuario, LocalDateTime ahora) {
        this.estado = resultado;
        this.usuarioResolucion = usuario;
        this.fechaResolucion = ahora;
    }

    /**
     * Vuelve a dejarla pendiente: se deshizo lo que la había resuelto.
     *
     * <p>No se crea una alerta nueva: es la misma, y su {@code createdAt}
     * sigue diciendo cuándo saltó de verdad.
     */
    public void reabrir() {
        this.estado = EstadoAlerta.ACTIVA;
        this.usuarioResolucion = null;
        this.fechaResolucion = null;
    }

    @PrePersist
    @PreUpdate
    private void validarConsistenciaEmpresa() {
        if (insumo != null && empresa != null
                && insumo.getEmpresa() != null
                && !insumo.getEmpresa().getId().equals(empresa.getId())) {
            throw new IllegalStateException(
                    "El insumo no pertenece a la empresa indicada en la alerta");
        }
    }
}
