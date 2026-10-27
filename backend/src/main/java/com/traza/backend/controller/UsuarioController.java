package com.traza.backend.controller;

import com.traza.backend.dto.usuario.UsuarioRequestDTO;
import com.traza.backend.dto.usuario.UsuarioResponseDTO;
import com.traza.backend.dto.usuario.UsuarioUpdateDTO;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Solo el dueño gestiona usuarios (D7). */
@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final TrazaMapper mapper;

    @GetMapping
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<List<UsuarioResponseDTO>> listar(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(
                usuarioService.deLaEmpresa(usuario.getEmpresa().getId()).stream()
                        .map(mapper::aUsuario)
                        .toList());
    }

    @PostMapping
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<UsuarioResponseDTO> crear(@Valid @RequestBody UsuarioRequestDTO request,
                                                    @AuthenticationPrincipal Usuario usuario) {
        Usuario creado = usuarioService.crear(request.getUsername(), request.getEmail(),
                request.getPassword(), request.getFirstName(), request.getLastName(),
                request.getRole(), usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.aUsuario(creado));
    }

    /** 409 si dejaría al restaurante sin dueño activo o si se edita el propio rol. */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<UsuarioResponseDTO> actualizar(@PathVariable Long id,
                                                         @RequestBody UsuarioUpdateDTO request,
                                                         @AuthenticationPrincipal Usuario usuario) {
        Usuario actualizado = usuarioService.actualizar(
                id, request.getRole(), request.getEnabled(), usuario);
        return ResponseEntity.ok(mapper.aUsuario(actualizado));
    }
}
