package com.traza.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ningún endpoint deja ver datos de otro restaurante.
 *
 * <p>Esta es la prueba que más importa de toda la fase: Traza es multi-tenant y
 * un fallo aquí no se ve en pantalla, se ve cuando un restaurante lee el
 * inventario de otro.
 *
 * <p>Se afirma <strong>404 y no 403</strong> a propósito: la API no debe
 * confirmar siquiera que ese id existe en alguna parte.
 */
class AislamientoMultiTenantTest extends AbstractPostgresContainerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;

    private String tokenA;
    private long insumoB;
    private long loteB;
    private long alertaB;
    private long movimientoB;

    @BeforeEach
    void prepararDosRestaurantes() throws Exception {
        tokenA = registrar();
        String tokenB = registrar();

        // El restaurante B monta su inventario: insumo, lote que vence mañana
        // (y por tanto alerta) y un uso que deja movimiento.
        insumoB = crearInsumo(tokenB);
        loteB = comprar(tokenB, insumoB);
        alertaB = getJson("/api/v1/alertas?estado=ACTIVA", tokenB).get(0).get("id").asLong();
        movimientoB = postOk("/api/v1/movimientos/uso-lote", tokenB, """
                {"loteId":%d,"cantidad":1}
                """.formatted(loteB), 201)
                .get("movimientos").get(0).get("id").asLong();
    }

    @Test
    @DisplayName("el insumo de otra empresa no existe")
    void insumoAjeno() throws Exception {
        esperar404(get("/api/v1/insumos/" + insumoB));
        esperar404(get("/api/v1/insumos/" + insumoB + "/lotes"));
        esperar404(get("/api/v1/insumos/" + insumoB + "/historial"));
    }

    @Test
    @DisplayName("el lote de otra empresa no existe, ni para leerlo ni para tocarlo")
    void loteAjeno() throws Exception {
        esperar404(get("/api/v1/lotes/" + loteB + "/historial"));
        esperar404(put("/api/v1/lotes/" + loteB)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"cantidadRestante":99}
                        """));
        esperar404(delete("/api/v1/lotes/" + loteB));
        esperar404(post("/api/v1/movimientos/uso-lote")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"loteId":%d,"cantidad":1}
                        """.formatted(loteB)));
        esperar404(post("/api/v1/movimientos/merma")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"loteId":%d}
                        """.formatted(loteB)));
    }

    @Test
    @DisplayName("la alerta de otra empresa no existe, ni para resolverla")
    void alertaAjena() throws Exception {
        esperar404(post("/api/v1/alertas/" + alertaB + "/usada")
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        esperar404(post("/api/v1/alertas/" + alertaB + "/malograda")
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        esperar404(patch("/api/v1/alertas/" + alertaB + "/leida"));
        esperar404(delete("/api/v1/alertas/" + alertaB));
    }

    @Test
    @DisplayName("los listados solo traen lo propio: ni un movimiento ajeno se cuela")
    void losListadosNoSeMezclan() throws Exception {
        assertThat(getJson("/api/v1/insumos", tokenA)).isEmpty();
        assertThat(getJson("/api/v1/alertas", tokenA)).isEmpty();
        assertThat(getJson("/api/v1/movimientos", tokenA)).isEmpty();
        assertThat(getJson("/api/v1/historial", tokenA)).isEmpty();
        assertThat(getJson("/api/v1/compras/lista", tokenA)).isEmpty();

        JsonNode inicio = getJson("/api/v1/inicio", tokenA);
        assertThat(inicio.get("vencenEstaSemana").asInt()).isZero();
        assertThat(inicio.get("vencePrimero")).isEmpty();

        // Y el movimiento de B existe, pero no para A.
        assertThat(movimientoB).isPositive();
        assertThat(getJson("/api/v1/movimientos?insumoId=" + insumoB, tokenA)).isEmpty();
    }

    @Test
    @DisplayName("usar un insumo ajeno tampoco funciona")
    void usarInsumoAjeno() throws Exception {
        esperar404(post("/api/v1/movimientos/uso")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"insumoId":%d,"cantidad":1}
                        """.formatted(insumoB)));

        esperar404(post("/api/v1/lotes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"insumoId":%d,"cantidad":5}
                        """.formatted(insumoB)));
    }

    // --- utilidades ---------------------------------------------------------

    /** Hace la peticion como el restaurante A y exige un 404. */
    private void esperar404(MockHttpServletRequestBuilder peticion) throws Exception {
        mockMvc.perform(peticion.header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    private String registrar() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"duenio_%s","email":"duenio_%s@x.pe",
                                 "password":"Traza2026x","firstName":"Rosa","lastName":"Huaman",
                                 "empresaNombre":"Restaurante %s"}
                                """.formatted(sufijo, sufijo, sufijo)))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString()).get("token").asText();
    }

    private long crearInsumo(String token) throws Exception {
        return postOk("/api/v1/insumos", token, """
                {"nombre":"Pollo","unidad":"KG","minimo":20,"costoUnitarioReferencia":11.50}
                """, 201).get("id").asLong();
    }

    private long comprar(String token, long insumoId) throws Exception {
        return postOk("/api/v1/lotes", token, """
                {"insumoId":%d,"cantidad":5,"fechaVencimiento":"%s","costoTotal":57.50}
                """.formatted(insumoId, LocalDate.now().plusDays(1)), 201)
                .get("id").asLong();
    }

    private JsonNode getJson(String ruta, String token) throws Exception {
        MvcResult resultado = mockMvc.perform(MockMvcRequestBuilders.get(ruta)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString());
    }

    private JsonNode postOk(String ruta, String token, String cuerpo, int esperado) throws Exception {
        MvcResult resultado = mockMvc.perform(post(ruta)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is(esperado))
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString());
    }
}
