package com.traza.backend.mapper;

import com.traza.backend.TestDatos;
import com.traza.backend.dto.alerta.AlertaResponseDTO;
import com.traza.backend.entity.Alerta;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Lote;
import com.traza.backend.entity.TipoAlerta;
import com.traza.backend.entity.Unidad;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lo que se lee en la tarjeta de una alerta sale de los datos de hoy, no del
 * texto que se guardo cuando la alerta nacio.
 */
class TrazaMapperTest {

    private static final int DIAS_AVISO = 7;

    private TrazaMapper mapper;
    private Empresa empresa;
    private Insumo salsa;

    @BeforeEach
    void setUp() {
        mapper = new TrazaMapper(TestDatos.reloj());
        empresa = TestDatos.empresa();
        salsa = TestDatos.insumo(empresa, 1L, "Salsa de ají", Unidad.BALDE, "2", "30.00");
    }

    @Test
    @DisplayName("el mensaje se recalcula: al dia siguiente ya no dice los dias de ayer")
    void elMensajeNoSeQuedaCongelado() {
        // La alerta nacio ayer diciendo "En 6 dias"; el lote vence en 4.
        Lote lote = TestDatos.lote(salsa, 10L, "3", TestDatos.HOY.plusDays(4));
        Alerta alerta = TestDatos.alertaVencePronto(lote);
        alerta.setMensaje("En 6 días: Salsa de ají · 5 baldes · úsala primero");

        AlertaResponseDTO dto = mapper.aAlerta(alerta, DIAS_AVISO);

        assertThat(dto.mensaje())
                .as("con la cantidad de ahora y los dias de hoy")
                .isEqualTo("En 4 días: Salsa de ají · 3 baldes · úsala primero");
        assertThat(dto.etiqueta())
                .as("el titulo y la etiqueta no pueden decir cosas distintas")
                .isEqualTo("En 4 días");
    }

    @Test
    @DisplayName("una alerta de stock bajo no tiene lote: se queda con su texto")
    void stockBajoConservaSuMensaje() {
        Alerta alerta = Alerta.builder()
                .id(1L)
                .empresa(empresa)
                .insumo(salsa)
                .tipo(TipoAlerta.STOCK_BAJO)
                .estado(EstadoAlerta.ACTIVA)
                .mensaje("Stock bajo: Salsa de ají · Quedan 1 balde · tu mínimo es 2 baldes")
                .createdAt(TestDatos.HOY.atTime(0, 5))
                .build();

        AlertaResponseDTO dto = mapper.aAlerta(alerta, DIAS_AVISO);

        assertThat(dto.mensaje()).isEqualTo(alerta.getMensaje());
        assertThat(dto.etiqueta()).isNull();
    }

    @Test
    @DisplayName("un movimiento trae su cantidad con signo y unidad, y el tipo en palabras")
    void elMovimientoTraeSusEtiquetas() {
        Lote lote = TestDatos.lote(salsa, 10L, "5", TestDatos.HOY.plusDays(4));
        var movimiento = TestDatos.movimiento(
                salsa, lote, com.traza.backend.entity.TipoMovimiento.USO,
                "2", "60.00", TestDatos.HOY.atTime(9, 0));

        var dto = mapper.aMovimiento(movimiento);

        assertThat(dto.cantidadEtiqueta()).isEqualTo("− 2 baldes");
        assertThat(dto.tipoEtiqueta()).isEqualTo("Uso");
    }

    @Test
    @DisplayName("el historial se lee como una frase, no como nombres de campo")
    void elHistorialSeLeeComoUnaFrase() {
        var creacion = com.traza.backend.entity.CambioRegistro.builder()
                .id(1L)
                .empresa(empresa)
                .tipoEntidad(com.traza.backend.entity.TipoEntidad.LOTE)
                .entidadId(10L)
                .entidadCodigo("L0011")
                .tipoCambio(com.traza.backend.entity.TipoCambio.CREACION)
                .campo("Creación")
                .valorNuevo("Salsa de ají · 5")
                .fecha(TestDatos.HOY.atTime(9, 0))
                .build();
        var edicion = com.traza.backend.entity.CambioRegistro.builder()
                .id(2L)
                .empresa(empresa)
                .tipoEntidad(com.traza.backend.entity.TipoEntidad.LOTE)
                .entidadId(10L)
                .entidadCodigo("L0011")
                .tipoCambio(com.traza.backend.entity.TipoCambio.EDICION)
                .campo("Fecha de vencimiento")
                .valorAnterior("27/11/2026")
                .valorNuevo("29/10/2026")
                .fecha(TestDatos.HOY.atTime(10, 0))
                .build();

        assertThat(mapper.aCambio(creacion).resumen())
                .as("antes salia \"Creó Creación\"")
                .isEqualTo("Registró la compra: Salsa de ají · 5");
        assertThat(mapper.aCambio(edicion).resumen())
                .isEqualTo("Corrigió la fecha de vencimiento: 27/11/2026 → 29/10/2026");
    }
}
