package com.traza.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "productos", uniqueConstraints = @UniqueConstraint(columnNames = {"sku", "empresa_id"}))
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(length = 500)
    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
    private String descripcion;

    @Column(nullable = false)
    private String sku;

    @Column(name = "stock_actual", nullable = false)
    @NotNull(message = "El stock actual es obligatorio")
    @Min(value = 0, message = "El stock actual no puede ser negativo")
    @Builder.Default
    private Integer stockActual = 0;

    @Column(name = "stock_minimo", nullable = false)
    @NotNull(message = "El stock mínimo es obligatorio")
    @Min(value = 0, message = "El stock mínimo no puede ser negativo")
    @Builder.Default
    private Integer stockMinimo = 0;

    @Column(name = "precio_venta", nullable = false, precision = 10, scale = 2)
    @NotNull(message = "El precio de venta es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false,
            message = "El precio de venta debe ser mayor a 0")
    @Digits(integer = 8, fraction = 2,
            message = "El precio no puede tener más de 8 enteros y 2 decimales")
    private BigDecimal precioVenta;

    @Column(precision = 10, scale = 2)
    @DecimalMin(value = "0.00", inclusive = true,
            message = "El costo no puede ser negativo")
    @Digits(integer = 8, fraction = 2,
            message = "El costo no puede tener más de 8 enteros y 2 decimales")
    private BigDecimal costo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_stock", nullable = false)
    @Builder.Default
    private EstadoStock estadoStock = EstadoStock.DISPONIBLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AlertaInventario> alertas = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "upc", length = 12)
    @Pattern(
            regexp = "^[0-9]{12}$",
            message = "El UPC debe contener exactamente 12 dígitos numéricos"
    )
    private String upc;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public void recalcularEstadoStock() {
        if (stockActual <= 0) {
            this.estadoStock = EstadoStock.AGOTADO;
        } else if (stockActual <= stockMinimo) {
            this.estadoStock = EstadoStock.BAJO;
        } else {
            this.estadoStock = EstadoStock.DISPONIBLE;
        }
    }
    @PrePersist
    @PreUpdate
    private void normalizar() {
        if (this.nombre != null) this.nombre = this.nombre.trim();
        if (this.sku != null)    this.sku    = this.sku.trim().toUpperCase();
        if (this.descripcion != null) this.descripcion = this.descripcion.trim();
    }
}

