package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.Empresa;
import com.traza.backend.repository.EmpresaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** D18: el proceso que mantiene las alertas al día. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProcesoDiarioServiceTest {

    @Mock private EmpresaRepository empresaRepository;
    @Mock private ProcesoEmpresaService procesoEmpresaService;
    @Mock private LoteService loteService;

    private ProcesoDiarioService servicio;

    @BeforeEach
    void setUp() {
        servicio = new ProcesoDiarioService(empresaRepository, procesoEmpresaService,
                loteService, TestDatos.reloj());
    }

    private Empresa empresa(Long id) {
        Empresa empresa = TestDatos.empresa();
        empresa.setId(id);
        return empresa;
    }

    @Test
    @DisplayName("cierra los vencidos y procesa cada empresa")
    void recorreTodasLasEmpresas() {
        when(empresaRepository.findAll()).thenReturn(List.of(empresa(1L), empresa(2L)));
        when(loteService.cerrarVencidos(any())).thenReturn(3);
        when(procesoEmpresaService.procesar(anyLong(), any())).thenReturn(2);

        var resumen = servicio.ejecutar();

        assertThat(resumen.lotesCerrados()).isEqualTo(3);
        assertThat(resumen.empresasProcesadas()).isEqualTo(2);
        assertThat(resumen.alertasCreadas()).isEqualTo(4);
        assertThat(resumen.empresasConError()).isZero();
        verify(loteService).cerrarVencidos(HOY);
    }

    @Test
    @DisplayName("si una empresa falla, se anota y se sigue con las demás")
    void unaEmpresaRotaNoDejaAlRestoSinAlertas() {
        when(empresaRepository.findAll())
                .thenReturn(List.of(empresa(1L), empresa(2L), empresa(3L)));
        when(procesoEmpresaService.procesar(eq(1L), any())).thenReturn(1);
        when(procesoEmpresaService.procesar(eq(2L), any()))
                .thenThrow(new IllegalStateException("dato raro en la empresa 2"));
        when(procesoEmpresaService.procesar(eq(3L), any())).thenReturn(1);

        var resumen = servicio.ejecutar();

        assertThat(resumen.empresasProcesadas())
                .as("la 1 y la 3 salen adelante")
                .isEqualTo(2);
        assertThat(resumen.empresasConError()).isEqualTo(1);
        assertThat(resumen.alertasCreadas()).isEqualTo(2);
        verify(procesoEmpresaService).procesar(eq(3L), any());
    }

    @Test
    @DisplayName("sin empresas no revienta")
    void sinEmpresas() {
        when(empresaRepository.findAll()).thenReturn(List.of());

        var resumen = servicio.ejecutar();

        assertThat(resumen.empresasProcesadas()).isZero();
        assertThat(resumen.alertasCreadas()).isZero();
    }

    @Test
    @DisplayName("el disparo al arrancar hace el mismo trabajo que el de las 00:05")
    void losDosDisparosHacenLoMismo() {
        when(empresaRepository.findAll()).thenReturn(List.of(empresa(1L)));

        servicio.ejecutarAlArrancar();
        servicio.ejecutarProgramado();

        // Dos pasadas completas: una por cada disparo.
        verify(loteService, times(2)).cerrarVencidos(any(LocalDate.class));
        verify(procesoEmpresaService, times(2)).procesar(eq(1L), any());
    }
}
