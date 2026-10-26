package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Una fila por empresa: lo que muestra el panel "Cómo te avisamos".
 *
 * <p>Los dos umbrales de estado de stock viven aquí y no en el código (D1), para
 * que un restaurante pueda ajustarlos sin tocar nada.
 */
@Entity
@Table(
        name = "configuracion_alerta_empresa",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_config_alerta_empresa",
                columnNames = "empresa_id")
)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracionAlertaEmpresa {

    public static final BigDecimal UMBRAL_STOCK_BAJO_POR_DEFECTO = new BigDecimal("0.50");
    public static final BigDecimal UMBRAL_QUEDA_POCO_POR_DEFECTO = new BigDecimal("1.00");
    public static final int DIAS_AVISO_VENCIMIENTO_POR_DEFECTO = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "aviso_en_app", nullable = false)
    @Builder.Default
    private boolean avisoEnApp = true;

    /** Hora del resumen diario, no la de generación de alertas (D18). */
    @Column(name = "hora_resumen_diario", nullable = false)
    @Builder.Default
    private LocalTime horaResumenDiario = LocalTime.of(7, 30);

    /** Opcional: sin correo, el resumen solo va en la app. */
    @Column(name = "correo_resumen")
    private String correoResumen;

    /** Por debajo de este múltiplo del mínimo, el estado es STOCK_BAJO (rojo). */
    @Column(name = "umbral_stock_bajo", nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal umbralStockBajo = UMBRAL_STOCK_BAJO_POR_DEFECTO;

    /** Por debajo de este múltiplo del mínimo, el estado es QUEDA_POCO (ámbar). */
    @Column(name = "umbral_queda_poco", nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal umbralQuedaPoco = UMBRAL_QUEDA_POCO_POR_DEFECTO;

    /** Con cuántos días de antelación avisa un vencimiento. */
    @Column(name = "dias_aviso_vencimiento", nullable = false)
    @Builder.Default
    private int diasAvisoVencimiento = DIAS_AVISO_VENCIMIENTO_POR_DEFECTO;

    /** La configuración por defecto de un restaurante recién creado. */
    public static ConfiguracionAlertaEmpresa porDefecto(Empresa empresa) {
        return ConfiguracionAlertaEmpresa.builder()
                .empresa(empresa)
                .build();
    }
}
