package com.traza.backend.controller;

import com.traza.backend.TestDatos;
import com.traza.backend.config.SecurityConfig;
import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.repository.ConfiguracionAlertaEmpresaRepository;
import com.traza.backend.security.JwtAuthenticationFilter;
import com.traza.backend.security.JwtService;
import com.traza.backend.service.HistorialService;
import com.traza.backend.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los endpoints del dueño le responden 403 al encargado (D7).
 *
 * <p>No basta con esconder el botón en la pantalla: si el encargado escribe la
 * ruta a mano, la API tiene que negarse.
 *
 * <p>El filtro JWT va de verdad y no mockeado: sin cabecera {@code Authorization}
 * deja pasar la petición de inmediato, y mockearlo haría que se tragara la
 * cadena entera y todo respondiera 200.
 */
@WebMvcTest(controllers = {UsuarioController.class, HistorialController.class,
        ConfiguracionAlertaController.class})
@Import({SecurityConfig.class, TrazaMapper.class, JwtAuthenticationFilter.class,
        SeguridadControllerTest.RelojDePrueba.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class SeguridadControllerTest {

    @TestConfiguration
    static class RelojDePrueba {
        @Bean
        Clock clock() {
            return TestDatos.reloj();
        }
    }

    @Autowired private MockMvc mockMvc;

    @MockitoBean private UsuarioService usuarioService;
    @MockitoBean private HistorialService historialService;
    @MockitoBean private ConfiguracionAlertaEmpresaRepository configuracionRepository;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private static final String USUARIO_VALIDO = """
            {"username":"ana","email":"ana@buensabor.pe","password":"Clave2026x",
             "firstName":"Ana","lastName":"Quispe","role":"ENCARGADO"}
            """;

    private static final String CONFIGURACION_VALIDA = """
            {"avisoEnApp":true,"horaResumenDiario":"07:30","correoResumen":null,
             "umbralStockBajo":0.50,"umbralQuedaPoco":1.00,"diasAvisoVencimiento":7}
            """;

    private Usuario duenio;
    private Usuario encargado;

    @BeforeEach
    void setUp() {
        Empresa empresa = TestDatos.empresa();
        duenio = TestDatos.duenio(empresa);
        encargado = TestDatos.encargado(empresa);

        when(usuarioService.deLaEmpresa(anyLong())).thenReturn(List.of());
        when(historialService.buscar(anyLong(), any(), any(), any(), any())).thenReturn(List.of());
        when(configuracionRepository.findByEmpresaId(anyLong()))
                .thenReturn(Optional.of(ConfiguracionAlertaEmpresa.porDefecto(empresa)));
    }

    @Test
    @DisplayName("el encargado no puede ver ni tocar los usuarios")
    void encargadoNoGestionaUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios").with(user(encargado)))
                .andExpect(status().isForbidden());

        // El cuerpo va valido a proposito: con uno invalido la validacion
        // responde 400 antes de que @PreAuthorize llegue a mirar el rol, y la
        // prueba no estaria afirmando nada sobre permisos.
        mockMvc.perform(post("/api/v1/usuarios").with(user(encargado))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(USUARIO_VALIDO))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/usuarios/1").with(user(encargado))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("el encargado no ve el historial general")
    void encargadoNoVeHistorialGeneral() throws Exception {
        mockMvc.perform(get("/api/v1/historial").with(user(encargado)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("el encargado no toca la configuración: de ahí salen los umbrales de toda la tabla")
    void encargadoNoTocaConfiguracion() throws Exception {
        mockMvc.perform(get("/api/v1/configuracion-alertas").with(user(encargado)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/configuracion-alertas").with(user(encargado))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIGURACION_VALIDA))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("el dueño sí entra a todos ellos")
    void elDuenioSiEntra() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios").with(user(duenio)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/historial").with(user(duenio)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/configuracion-alertas").with(user(duenio)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("sin autenticar es 401, no 403 (D29)")
    void sinAutenticar() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/historial")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/configuracion-alertas")).andExpect(status().isUnauthorized());
    }

    /** CSRF está desactivado en la app, pero el post-processor no estorba. */
    private static org.springframework.test.web.servlet.request.RequestPostProcessor csrf() {
        return org.springframework.security.test.web.servlet.request
                .SecurityMockMvcRequestPostProcessors.csrf();
    }
}
