package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "alertas_inventario")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertaInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAlerta tipo;

    @Column(nullable = false)
    private String mensaje;

    @Column(nullable = false)
    @Builder.Default
    private boolean leida = false;

    @Column(name = "fecha_leida")
    private LocalDateTime fechaLeida;   // se rellena cuando leida pasa a true

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public void marcarComoLeida() {
        this.leida = true;
        this.fechaLeida = LocalDateTime.now();
    }
    @PrePersist
    @PreUpdate
    private void validarConsistenciaEmpresa() {
        if (producto != null && empresa != null
                && !producto.getEmpresa().getId().equals(empresa.getId())) {
            throw new IllegalStateException(
                    "El producto no pertenece a la empresa indicada en la alerta"
            );
        }
    }
}
