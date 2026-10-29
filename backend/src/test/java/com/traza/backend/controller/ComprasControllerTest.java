package com.traza.backend.controller;

import com.traza.backend.TestDatos;
import com.traza.backend.config.SecurityConfig;
import com.traza.backend.domain.PerdidasCalculator;
import com.traza.backend.domain.PerdidasCalculator.EventoPerdida;
import com.traza.backend.domain.PerdidasCalculator.Motivo;
import com.traza.backend.entity.*;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.security.JwtAuthenticationFilter;
import com.traza.backend.security.JwtService;
import com.traza.backend.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * D27: el encargado ve <strong>qué</strong> se botó, pero no <strong>cuánto</strong>
 * costó. El filtro está en el backend, no en la pantalla: si solo escondiéramos
 * la cifra en la UI, seguiría viajando en la respuesta.
 */
@WebMvcTest(controllers = ComprasController.class)
@Import({SecurityConfig.class, TrazaMapper.class, JwtAuthenticationFilter.class,
        ComprasControllerTest.RelojDePrueba.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class ComprasControllerTest {

    @TestConfiguration
    static class RelojDePrueba {
        @Bean
        Clock clock() {
            return TestDatos.reloj();
        }
    }

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ListaComprasService listaComprasService;
    @MockitoBean private ResumenComprasService resumenComprasService;
    @MockitoBean private ComprasService comprasService;
    @MockitoBean private StockService stockService;
    @MockitoBean private com.traza.backend.repository.LoteRepository loteRepository;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private Empresa empresa;
    private Usuario duenio;
    private Usuario encargado;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        duenio = TestDatos.duenio(empresa);
        encargado = TestDatos.encargado(empresa);
        when(listaComprasService.listaDe(any())).thenReturn(List.of());
    }

    /** Un resumen con una pérdida real, visto por el rol que se le pase. */
    private void resumenCon(Usuario usuario) {
        Insumo crema = TestDatos.insumo(empresa, 20L, "Crema de ají", Unidad.BALDE, "2", "15.00");

        var perdidas = PerdidasCalculator.calcular(
                List.of(new EventoPerdida("Crema de ají", "L0001", new BigDecimal("2"),
                        Unidad.BALDE, new BigDecimal("30.00"), TestDatos.HOY, Motivo.SE_MALOGRO)),
                List.of(new EventoPerdida("Crema de ají", "L0000", new BigDecimal("1"),
                        Unidad.BALDE, new BigDecimal("15.00"),
                        TestDatos.HOY.minusDays(9), Motivo.VENCIO)));

        var cobertura = new ResumenComprasService.Cobertura(crema, new BigDecimal("3"),
                new com.traza.backend.domain.ConsumoCalculator.Consumo(
                        BigDecimal.ONE, true, 28, 10, 3, 2));

        when(resumenComprasService.generar(any())).thenReturn(
                new ResumenComprasService.ResumenCompras(
                        List.of(cobertura), List.of(), perdidas,
                        usuario.getRole().esDuenio()));
    }

    @Test
    @DisplayName("al dueño le llegan los montos en soles")
    void duenioVeMontos() throws Exception {
        resumenCon(duenio);

        mockMvc.perform(get("/api/v1/compras/resumen").with(user(duenio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.botado.total").value(30.00))
                .andExpect(jsonPath("$.botado.semanaAnterior").value(15.00))
                .andExpect(jsonPath("$.botado.items", hasSize(1)));
    }

    @Test
    @DisplayName("al encargado los montos le llegan en null, pero la lista de lo botado no")
    void encargadoSinMontos() throws Exception {
        resumenCon(encargado);

        mockMvc.perform(get("/api/v1/compras/resumen").with(user(encargado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.botado.total").doesNotExist())
                .andExpect(jsonPath("$.botado.semanaAnterior").doesNotExist())
                .andExpect(jsonPath("$.botado.items", hasSize(1)))
                .andExpect(jsonPath("$.botado.items[0].insumoNombre").value("Crema de ají"))
                .andExpect(jsonPath("$.botado.items[0].motivo").value("Se malogró"));
    }

    @Test
    @DisplayName("la sección Compras la ven los dos roles (D27)")
    void losDosRolesEntran() throws Exception {
        resumenCon(duenio);
        mockMvc.perform(get("/api/v1/compras/lista").with(user(duenio)))
                .andExpect(status().isOk());

        resumenCon(encargado);
        mockMvc.perform(get("/api/v1/compras/lista").with(user(encargado)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("los textos llegan ya armados: la pantalla no vuelve a pluralizar")
    void lasEtiquetasVienenDeLaApi() throws Exception {
        resumenCon(duenio);

        mockMvc.perform(get("/api/v1/compras/resumen").with(user(duenio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.botado.items[0].cantidadEtiqueta").value("2 baldes"))
                .andExpect(jsonPath("$.cobertura[0].stockEtiqueta").value("3 baldes"))
                .andExpect(jsonPath("$.cobertura[0].consumoEtiqueta").value("usas ~1 balde al día"))
                .andExpect(jsonPath("$.cobertura[0].minimoCubreEtiqueta")
                        .value("Tu mínimo de 2 baldes te cubre 2 días"));
    }

    @Test
    @DisplayName("sin token no se ve nada: 401")
    void sinToken() throws Exception {
        mockMvc.perform(get("/api/v1/compras/resumen"))
                .andExpect(status().isUnauthorized());
    }

    private static org.hamcrest.Matcher<java.util.Collection<?>> hasSize(int size) {
        return org.hamcrest.Matchers.hasSize(size);
    }
}
