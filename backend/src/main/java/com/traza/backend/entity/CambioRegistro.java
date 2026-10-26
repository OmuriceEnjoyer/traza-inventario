package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Historial de modificaciones (E7 #3): qué cambió, de qué a qué, quién y cuándo.
 *
 * <p>Una fila <strong>por campo modificado</strong>, no una por operación: así la
 * vista muestra "Fecha de vencimiento: 30/10 → 30/11" en vez de un JSON.
 */
@Entity
@Table(name = "cambios_registro", indexes = {
        @Index(name = "idx_cambio_empresa_fecha", columnList = "empresa_id, fecha"),
        @Index(name = "idx_cambio_entidad", columnList = "tipo_entidad, entidad_id")
})
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CambioRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_entidad", nullable = false, length = 10)
    private TipoEntidad tipoEntidad;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    /** El código visible de la entidad en el momento del cambio ("#0042"). */
    @Column(name = "entidad_codigo", length = 10)
    private String entidadCodigo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_cambio", nullable = false, length = 15)
    private TipoCambio tipoCambio;

    /** Nombre legible: "Fecha de vencimiento", "Cantidad", "Mínimo". */
    @Column(nullable = false, length = 60)
    private String campo;

    /** Ya formateado para mostrar. Nulo en una creación. */
    @Column(name = "valor_anterior", length = 200)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 200)
    private String valorNuevo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** La asigna el servicio desde el Clock: el historial se filtra por fecha. */
    @Column(nullable = false)
    private LocalDateTime fecha;
}
