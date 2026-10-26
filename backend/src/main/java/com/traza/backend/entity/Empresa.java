package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** El restaurante. Toda entidad de negocio cuelga de aquí. */
@Entity
@Table(name = "empresas")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(unique = true)
    private String ruc;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false, unique = true)
    private String email;

    @OneToMany(mappedBy = "empresa", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Usuario> usuarios = new ArrayList<>();

    @OneToMany(mappedBy = "empresa", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Insumo> insumos = new ArrayList<>();

    // --- Contadores de código visible (E7 #2) ------------------------------
    // Correlativos por empresa. No se usa MAX(codigo)+1 porque los lotes se
    // pueden borrar y se reutilizarían códigos que el historial ya menciona.

    @Column(name = "siguiente_codigo_insumo", nullable = false)
    @Builder.Default
    private int siguienteCodigoInsumo = 1;

    @Column(name = "siguiente_codigo_lote", nullable = false)
    @Builder.Default
    private int siguienteCodigoLote = 1;

    /** "0042" */
    public String siguienteCodigoInsumo() {
        return String.format("%04d", siguienteCodigoInsumo++);
    }

    /** "L0137" */
    public String siguienteCodigoLote() {
        return String.format("L%04d", siguienteCodigoLote++);
    }

    @PrePersist
    @PreUpdate
    private void normalizar() {
        if (nombre != null) {
            nombre = nombre.trim();
        }
        if (ruc != null) {
            ruc = ruc.trim();
        }
    }
}
