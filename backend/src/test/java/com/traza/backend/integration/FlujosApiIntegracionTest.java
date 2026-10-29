package com.traza.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.EstadoLote;
import com.traza.backend.repository.AlertaRepository;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.service.ProcesoDiarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los flujos que de verdad importan, por HTTP y contra PostgreSQL.
 *
 * <p>Las pruebas de controlador con mocks comprueban que cada pieza habla bien;
 * estas comprueban que, encadenadas, hacen lo que el restaurante espera.
 */
class FlujosApiIntegracionTest extends AbstractPostgresContainerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private ProcesoDiarioService procesoDiarioService;
    @Autowired private LoteRepository loteRepository;
    @Autowired private AlertaRepository alertaRepository;

    // --- utilidades ---------------------------------------------------------

    /** Registra un restaurante nuevo y devuelve su token. Cada prueba, el suyo. */
    private String registrarRestaurante() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String cuerpo = """
                {"username":"duenio_%s","email":"duenio_%s@buensabor.pe",
                 "password":"Traza2026x","firstName":"Rosa","lastName":"Huaman",
                 "empresaNombre":"Polleria %s"}
                """.formatted(sufijo, sufijo, sufijo);

        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn();
        return leer(resultado).get("token").asText();
    }

    private JsonNode leer(MvcResult resultado) throws Exception {
        return json.readTree(resultado.getResponse().getContentAsString());
    }

    private JsonNode getJson(String ruta, String token) throws Exception {
        return leer(mockMvc.perform(MockMvcRequestBuilders.get(ruta).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn());
    }

    private JsonNode postOk(String ruta, String token, String cuerpo, int esperado) throws Exception {
        return leer(mockMvc.perform(post(ruta)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is(esperado))
                .andReturn());
    }

    private long crearInsumo(String token, String nombre, String unidad,
                             int minimo, String costo) throws Exception {
        String cuerpo = """
                {"nombre":"%s","unidad":"%s","minimo":%d,"costoUnitarioReferencia":%s}
                """.formatted(nombre, unidad, minimo, costo);
        return postOk("/api/v1/insumos", token, cuerpo, 201).get("id").asLong();
    }

    private long comprar(String token, long insumoId, String cantidad,
                         LocalDate vence, String costoTotal) throws Exception {
        String cuerpo = """
                {"insumoId":%d,"cantidad":%s,"fechaVencimiento":%s,"costoTotal":%s}
                """.formatted(insumoId, cantidad,
                vence == null ? "null" : "\"" + vence + "\"", costoTotal);
        return postOk("/api/v1/lotes", token, cuerpo, 201).get("id").asLong();
    }

    @Test
    @DisplayName("un insumo nace con 0 y su minimo avisa en el acto, no a las 00:05 (D40)")
    void crearUnInsumoYaAvisaDeStockBajo() throws Exception {
        String token = registrarRestaurante();
        crearInsumo(token, "Culantro", "GRAMO", 100, "0.02");

        JsonNode alertas = getJson("/api/v1/alertas?estado=ACTIVA", token);

        assertThat(alertas).singleElement()
                .extracting(a -> a.get("tipo").asText())
                .isEqualTo("STOCK_BAJO");
    }

    @Test
    @DisplayName("deshacer un uso tambien se lleva la alerta que ese uso provoco")
    void deshacerUnUsoCierraSuAlertaDeStockBajo() throws Exception {
        String token = registrarRestaurante();
        long culantro = crearInsumo(token, "Culantro", "GRAMO", 100, "0.02");
        comprar(token, culantro, "200", null, "4.00");
        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("con 200 sobre un minimo de 100 no hay nada que avisar")
                .isEmpty();

        JsonNode uso = postOk("/api/v1/movimientos/uso", token,
                """
                {"insumoId":%d,"cantidad":200}
                """.formatted(culantro), 201);
        long movimiento = uso.get("movimientos").get(0).get("id").asLong();
        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("sin nada en la nevera, el aviso sale en el acto")
                .hasSize(1);

        postOk("/api/v1/movimientos/deshacer", token,
                """
                {"movimientoIds":[%d]}
                """.formatted(movimiento), 200);

        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("el stock volvio: la alerta no puede seguir diciendo que quedan 0")
                .isEmpty();
    }

    @Test
    @DisplayName("dar de baja un insumo se lleva sus avisos pendientes (D42)")
    void darDeBajaCierraSusAlertas() throws Exception {
        String token = registrarRestaurante();
        long culantro = crearInsumo(token, "Culantro", "GRAMO", 100, "0.02");
        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("nace en cero bajo su minimo, asi que avisa (D40)")
                .hasSize(1);

        mockMvc.perform(delete("/api/v1/insumos/" + culantro)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("ya no se vende: comprarlo no es una tarea pendiente")
                .isEmpty();
    }

    @Test
    @DisplayName("si la compra falla, el insumo nuevo no se queda suelto (D39)")
    void insumoYCompraVanJuntosONoVan() throws Exception {
        String token = registrarRestaurante();
        String cuerpo = """
                {"cantidad":0,
                 "insumoNuevo":{"nombre":"Zanahoria","unidad":"UNIDAD",
                                "minimo":10,"costoUnitarioReferencia":0.5}}
                """;

        mockMvc.perform(post("/api/v1/lotes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest());

        assertThat(getJson("/api/v1/insumos", token))
                .as("la cantidad era invalida: no puede quedar la zanahoria")
                .isEmpty();
    }

    @Test
    @DisplayName("la compra con insumo nuevo crea los dos de una vez (D39)")
    void comprarAlgoQueNoEstabaEnLaLista() throws Exception {
        String token = registrarRestaurante();
        String cuerpo = """
                {"cantidad":5,"fechaVencimiento":null,
                 "insumoNuevo":{"nombre":"Zanahoria","unidad":"UNIDAD",
                                "minimo":10,"costoUnitarioReferencia":0.5}}
                """;

        JsonNode lote = postOk("/api/v1/lotes", token, cuerpo, 201);

        assertThat(lote.get("insumoNombre").asText()).isEqualTo("Zanahoria");
        assertThat(getJson("/api/v1/insumos", token)).singleElement()
                .extracting(i -> i.get("hayEtiqueta").asText())
                .isEqualTo("5 unidades");
    }

    // --- flujo 1 ------------------------------------------------------------

    @Test
    @DisplayName("compra → uso FEFO → stock: se consume primero lo que vence antes")
    void compraUsoFefoYStock() throws Exception {
        String token = registrarRestaurante();
        LocalDate hoy = LocalDate.now();

        long pollo = crearInsumo(token, "Pollo", "KG", 20, "11.50");
        long loteQueVenceAntes = comprar(token, pollo, "5", hoy.plusDays(2), "57.50");
        long loteQueVenceDespues = comprar(token, pollo, "10", hoy.plusDays(20), "115.00");

        JsonNode resultado = postOk("/api/v1/movimientos/uso", token,
                """
                {"insumoId":%d,"cantidad":8}
                """.formatted(pollo), 201);

        assertThat(resultado.get("movimientos")).hasSize(2);
        assertThat(resultado.get("movimientos").get(0).get("loteId").asLong())
                .as("primero el que vence antes")
                .isEqualTo(loteQueVenceAntes);
        assertThat(resultado.get("movimientos").get(0).get("cantidad").asDouble()).isEqualTo(5.0);
        assertThat(resultado.get("movimientos").get(1).get("cantidad").asDouble()).isEqualTo(3.0);

        assertThat(resultado.get("stockResultante").asDouble()).isEqualTo(7.0);
        assertThat(resultado.get("estadoResultante").asText())
                .as("7 de minimo 20 es menos de la mitad")
                .isEqualTo("STOCK_BAJO");

        assertThat(loteRepository.findById(loteQueVenceAntes).orElseThrow().getEstado())
                .isEqualTo(EstadoLote.AGOTADO);
        assertThat(loteRepository.findById(loteQueVenceDespues).orElseThrow().getCantidadRestante())
                .isEqualByComparingTo("7");

        // Y la tabla de Stock lo refleja sin que nadie escriba el stock.
        JsonNode fila = getJson("/api/v1/insumos", token).get(0);
        assertThat(fila.get("stockActual").asDouble()).isEqualTo(7.0);
        assertThat(fila.get("bajoElMinimo").asBoolean()).isTrue();
    }

    // --- flujo 2 ------------------------------------------------------------

    @Test
    @DisplayName("alerta de vencimiento → 'Ya la usé' → RESUELTA_USADA con la misma marca (D14)")
    @Transactional
    void alertaResueltaUsando() throws Exception {
        String token = registrarRestaurante();
        LocalDate hoy = LocalDate.now();

        long salsa = crearInsumo(token, "Salsa de ají", "BALDE", 2, "28.00");
        long lote = comprar(token, salsa, "5", hoy.plusDays(1), "140.00");

        // La compra ya deja la alerta creada porque entra en la ventana de aviso (D18).
        JsonNode alertas = getJson("/api/v1/alertas?estado=ACTIVA", token);
        assertThat(alertas).hasSize(1);
        JsonNode alerta = alertas.get(0);
        assertThat(alerta.get("tipo").asText()).isEqualTo("VENCE_PRONTO");
        assertThat(alerta.get("loteId").asLong()).isEqualTo(lote);
        assertThat(alerta.get("etiqueta").asText()).isEqualTo("Vence mañana");
        assertThat(alerta.get("acciones").toString()).contains("YA_LA_USE", "SE_MALOGRO");

        long alertaId = alerta.get("id").asLong();
        JsonNode resultado = postOk("/api/v1/alertas/" + alertaId + "/usada", token,
                """
                {"cantidad":5}
                """, 200);

        assertThat(resultado.get("movimientoCreado").asBoolean()).isTrue();
        assertThat(resultado.get("movimiento").get("alertaOrigenId").asLong())
                .as("el movimiento recuerda de que alerta nacio")
                .isEqualTo(alertaId);

        var alertaGuardada = alertaRepository.findById(alertaId).orElseThrow();
        assertThat(alertaGuardada.getEstado()).isEqualTo(EstadoAlerta.RESUELTA_USADA);
        assertThat(alertaGuardada.getFechaResolucion())
                .as("D14: la resolucion lleva la misma marca que su movimiento")
                .isEqualTo(java.time.LocalDateTime.parse(
                        resultado.get("movimiento").get("fecha").asText()));

        assertThat(loteRepository.findById(lote).orElseThrow().getEstado())
                .isEqualTo(EstadoLote.AGOTADO);
    }

    // --- flujo 3 ------------------------------------------------------------

    @Test
    @DisplayName("merma parcial → aparece en /compras/resumen, y el resto vencido va aparte (D30)")
    void mermaParcialEnElResumen() throws Exception {
        String token = registrarRestaurante();
        LocalDate hoy = LocalDate.now();

        long crema = crearInsumo(token, "Crema de ají", "BALDE", 2, "15.00");
        // Vence ayer: el proceso diario lo cerrara y congelara lo que sobre.
        long lote = comprar(token, crema, "5", hoy.minusDays(1), "75.00");

        postOk("/api/v1/movimientos/merma", token,
                """
                {"loteId":%d,"cantidad":1,"motivo":"se malogro"}
                """.formatted(lote), 201);

        // Cierra lo vencido: congela el resto como perdida (D30).
        procesoDiarioService.ejecutar();

        JsonNode botado = getJson("/api/v1/compras/resumen", token).get("botado");

        assertThat(botado.get("items"))
                .as("dos perdidas distintas del mismo lote: la que se boto y la que vencio")
                .hasSize(2);
        assertThat(botado.get("total").asDouble())
                .as("1 balde mermado (15) + 4 vencidos (60)")
                .isEqualTo(75.00);

        var loteGuardado = loteRepository.findById(lote).orElseThrow();
        assertThat(loteGuardado.getEstado()).isEqualTo(EstadoLote.VENCIDO);
        assertThat(loteGuardado.getCantidadPerdida())
                .as("solo se congela lo que quedaba, no lo que ya se habia mermado")
                .isEqualByComparingTo("4");
        assertThat(loteGuardado.getValorPerdido()).isEqualByComparingTo("60.00");
    }

    @Test
    @DisplayName("mermar un lote ya vencido no vuelve a contar la perdida (D17, D30)")
    void mermarLoteYaVencidoNoDuplica() throws Exception {
        String token = registrarRestaurante();
        LocalDate hoy = LocalDate.now();

        long crema = crearInsumo(token, "Crema de ají", "BALDE", 2, "15.00");
        long lote = comprar(token, crema, "4", hoy.minusDays(1), "60.00");
        procesoDiarioService.ejecutar();

        BigDecimal antes = getJson("/api/v1/compras/resumen", token)
                .get("botado").get("total").decimalValue();

        // El usuario toca "Se malogro" sobre la alerta de vencido: es lo natural.
        JsonNode resultado = postOk("/api/v1/movimientos/merma", token,
                """
                {"loteId":%d,"motivo":"se malogro"}
                """.formatted(lote), 201);

        assertThat(resultado.get("movimientos")).isEmpty();
        assertThat(getJson("/api/v1/compras/resumen", token).get("botado").get("total").decimalValue())
                .as("la perdida ya se conto al vencer")
                .isEqualByComparingTo(antes);
    }

    // --- extras del checklist -----------------------------------------------

    @Test
    @DisplayName("un lote que vence lejos NO crea alerta al comprarlo")
    void compraLejanaNoAvisa() throws Exception {
        String token = registrarRestaurante();
        long papa = crearInsumo(token, "Papa", "SACO", 4, "65.00");

        comprar(token, papa, "6", LocalDate.now().plusDays(60), "390.00");

        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token))
                .as("avisar con 60 dias de antelacion seria ruido")
                .isEmpty();
    }

    @Test
    @DisplayName("descartar una alerta la deja en DESCARTADA, no la borra")
    void descartarNoBorra() throws Exception {
        String token = registrarRestaurante();
        long salsa = crearInsumo(token, "Salsa de ají", "BALDE", 2, "28.00");
        comprar(token, salsa, "5", LocalDate.now().plusDays(1), "140.00");

        long alertaId = getJson("/api/v1/alertas?estado=ACTIVA", token).get(0).get("id").asLong();

        mockMvc.perform(delete("/api/v1/alertas/" + alertaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        var alerta = alertaRepository.findById(alertaId);
        assertThat(alerta).as("la fila sigue ahi").isPresent();
        assertThat(alerta.orElseThrow().getEstado()).isEqualTo(EstadoAlerta.DESCARTADA);
        assertThat(getJson("/api/v1/alertas?estado=ACTIVA", token)).isEmpty();
    }

    @Test
    @DisplayName("el unico dueno no puede deshabilitarse: 409")
    void unicoDuenioNoSeDeshabilita() throws Exception {
        String token = registrarRestaurante();
        long yo = getJson("/api/v1/usuarios", token).get(0).get("id").asLong();

        mockMvc.perform(patch("/api/v1/usuarios/" + yo)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled":false}
                                """))
                .andExpect(status().isConflict());
    }
}
