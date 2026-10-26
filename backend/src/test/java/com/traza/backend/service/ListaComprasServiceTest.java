package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Unidad;
import com.traza.backend.service.ListaComprasService.ItemCompra;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * La lista se deriva de estar bajo el mínimo (D20): no hay nada que marcar.
 */
@ExtendWith(MockitoExtension.class)
class ListaComprasServiceTest {

    @Mock private InsumoService insumoService;
    @Mock private StockService stockService;

    private ListaComprasService servicio;
    private Empresa empresa;
    private Insumo pollo;
    private Insumo aceite;
    private Insumo mayonesa;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        // Las tres filas del prototipo.
        pollo = TestDatos.insumo(empresa, 1L, "Pollo", Unidad.KG, "20", "10.00");
        aceite = TestDatos.insumo(empresa, 2L, "Aceite", Unidad.BIDON, "3", "45.00");
        mayonesa = TestDatos.insumo(empresa, 3L, "Mayonesa", Unidad.BALDE, "2", "30.00");
        servicio = new ListaComprasService(insumoService, stockService);

        when(insumoService.activosDe(anyLong())).thenReturn(List.of(pollo, aceite, mayonesa));
        when(stockService.stockPorInsumo(anyLong())).thenReturn(Map.of(
                pollo.getId(), new BigDecimal("8"),
                aceite.getId(), new BigDecimal("2"),
                mayonesa.getId(), new BigDecimal("3")));
    }

    @Test
    @DisplayName("entran solo los insumos bajo el mínimo, aunque tengan colores distintos")
    void entranLosQueEstanBajoElMinimo() {
        List<ItemCompra> lista = servicio.listaDe(empresa.getId());

        assertThat(lista).extracting(ItemCompra::nombre)
                .as("Pollo es rojo y Aceite ámbar, pero los dos están bajo el mínimo")
                .containsExactly("Aceite", "Pollo");
        assertThat(lista).extracting(ItemCompra::nombre).doesNotContain("Mayonesa");
    }

    @Test
    @DisplayName("la cantidad sugerida es lo que falta para volver al mínimo")
    void cantidadSugerida() {
        List<ItemCompra> lista = servicio.listaDe(empresa.getId());

        ItemCompra item = lista.stream()
                .filter(i -> i.nombre().equals("Pollo"))
                .findFirst().orElseThrow();

        assertThat(item.hay()).isEqualByComparingTo("8");
        assertThat(item.minimo()).isEqualByComparingTo("20");
        assertThat(item.comprar())
                .as("20 de mínimo menos los 8 que hay")
                .isEqualByComparingTo("12");
    }

    @Test
    @DisplayName("un insumo sin stock registrado también entra si tiene mínimo")
    void insumoSinStock() {
        when(stockService.stockPorInsumo(anyLong())).thenReturn(Map.of());

        List<ItemCompra> lista = servicio.listaDe(empresa.getId());

        assertThat(lista).hasSize(3);
        assertThat(lista.get(0).comprar()).isEqualByComparingTo(lista.get(0).minimo());
    }
}
