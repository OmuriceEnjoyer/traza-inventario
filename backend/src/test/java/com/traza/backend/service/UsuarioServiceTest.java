package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.Role;
import com.traza.backend.entity.Usuario;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private UsuarioService servicio;
    private Empresa empresa;
    private Usuario duenio;
    private Usuario encargado;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        duenio = TestDatos.duenio(empresa);
        encargado = TestDatos.encargado(empresa);
        servicio = new UsuarioService(usuarioRepository, passwordEncoder);

        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(usuarioRepository.findByIdAndEmpresaId(duenio.getId(), empresa.getId()))
                .thenReturn(Optional.of(duenio));
        when(usuarioRepository.findByIdAndEmpresaId(encargado.getId(), empresa.getId()))
                .thenReturn(Optional.of(encargado));
    }

    /** Cuántos dueños activos cree el repositorio que hay. */
    private void hayDuenios(long cuantos) {
        when(usuarioRepository.countByEmpresaIdAndRoleAndEnabledTrue(anyLong(), any()))
                .thenReturn(cuantos);
    }

    @Nested
    @DisplayName("Crear encargados")
    class Crear {

        @Test
        @DisplayName("por defecto el usuario nuevo es encargado")
        void porDefectoEncargado() {
            Usuario creado = servicio.crear("ana", "ana@x.pe", "Clave2026x",
                    "Ana", "Quispe", null, duenio);

            assertThat(creado.getRole()).isEqualTo(Role.ENCARGADO);
            assertThat(creado.getEmpresa()).isEqualTo(empresa);
            assertThat(creado.isEnabled()).isTrue();
        }

        @Test
        @DisplayName("nace en la empresa de quien lo crea, no en una que mande el cliente")
        void heredaLaEmpresaDelCreador() {
            Usuario creado = servicio.crear("ana", "ana@x.pe", "Clave2026x",
                    "Ana", "Quispe", Role.DUENO, duenio);

            assertThat(creado.getEmpresa().getId()).isEqualTo(empresa.getId());
        }

        @Test
        @DisplayName("un usuario repetido da conflicto")
        void usuarioRepetido() {
            when(usuarioRepository.existsByUsername("ana")).thenReturn(true);

            assertThatThrownBy(() -> servicio.crear("ana", "ana@x.pe", "Clave2026x",
                    "Ana", "Quispe", null, duenio))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("ya está en uso");
        }
    }

    @Nested
    @DisplayName("No dejar el restaurante sin dueño")
    class Cerrojos {

        @Test
        @DisplayName("el dueño no puede cambiarse el rol a sí mismo")
        void noPuedeCambiarseElRol() {
            hayDuenios(2);   // aunque haya otro dueño, sigue sin poder

            assertThatThrownBy(() -> servicio.actualizar(duenio.getId(), Role.ENCARGADO, null, duenio))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("a ti mismo");

            assertThat(duenio.getRole()).isEqualTo(Role.DUENO);
        }

        @Test
        @DisplayName("el único dueño activo no puede deshabilitarse")
        void unicoDuenioNoPuedeDeshabilitarse() {
            hayDuenios(1);

            assertThatThrownBy(() -> servicio.actualizar(duenio.getId(), null, false, duenio))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("único dueño activo");

            assertThat(duenio.isEnabled()).isTrue();
        }

        @Test
        @DisplayName("habiendo otro dueño activo, sí se puede deshabilitar a uno")
        void conOtroDuenioSiSePuede() {
            hayDuenios(2);
            Usuario otroDuenio = TestDatos.duenio(empresa);
            otroDuenio.setId(9L);
            when(usuarioRepository.findByIdAndEmpresaId(9L, empresa.getId()))
                    .thenReturn(Optional.of(otroDuenio));

            servicio.actualizar(9L, null, false, duenio);

            assertThat(otroDuenio.isEnabled()).isFalse();
        }

        @Test
        @DisplayName("deshabilitar a un encargado nunca se bloquea")
        void deshabilitarEncargado() {
            hayDuenios(1);

            servicio.actualizar(encargado.getId(), null, false, duenio);

            assertThat(encargado.isEnabled()).isFalse();
        }

        @Test
        @DisplayName("ascender a un encargado a dueño sí se puede")
        void ascenderEncargado() {
            hayDuenios(1);

            servicio.actualizar(encargado.getId(), Role.DUENO, null, duenio);

            assertThat(encargado.getRole()).isEqualTo(Role.DUENO);
        }
    }

    @Test
    @DisplayName("un usuario de otra empresa no existe: 404, no 403")
    void usuarioDeOtraEmpresa() {
        when(usuarioRepository.findByIdAndEmpresaId(99L, empresa.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.actualizar(99L, Role.ENCARGADO, null, duenio))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
