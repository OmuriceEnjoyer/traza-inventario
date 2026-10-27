package com.traza.backend.service;

import com.traza.backend.dto.auth.AuthResponseDTO;
import com.traza.backend.dto.auth.LoginRequestDTO;
import com.traza.backend.dto.auth.RegisterRequestDTO;
import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.Role;
import com.traza.backend.entity.Usuario;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.repository.ConfiguracionAlertaEmpresaRepository;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.UsuarioRepository;
import com.traza.backend.security.JwtService;
import com.traza.backend.event.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final ConfiguracionAlertaEmpresaRepository configuracionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO request) {
        if (usuarioRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("El username '" + request.getUsername() + "' ya está en uso");
        }
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("El email '" + request.getEmail() + "' ya está en uso");
        }

        Empresa empresa = Empresa.builder()
                .nombre(request.getEmpresaNombre())
                .email(request.getEmail())
                .build();
        empresa = empresaRepository.save(empresa);

        // Todo restaurante nace con su configuración: de ahí salen los umbrales
        // de estado de stock (D1) y los días de aviso de vencimiento.
        configuracionRepository.save(ConfiguracionAlertaEmpresa.porDefecto(empresa));

        Usuario usuario = Usuario.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.DUENO)
                .empresa(empresa)
                .enabled(true)
                .build();
        usuarioRepository.save(usuario);
        eventPublisher.publishEvent(new UserRegisteredEvent(this, usuario.getEmail(), usuario.getFirstName(), empresa.getNombre()));

        String token = jwtService.generateToken(usuario);
        return buildAuthResponse(usuario, token);
    }

    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        Usuario usuario = usuarioRepository.findByUsername(request.getUsername())
                .orElseThrow();

        String token = jwtService.generateToken(usuario);
        return buildAuthResponse(usuario, token);
    }

    private AuthResponseDTO buildAuthResponse(Usuario usuario, String token) {
        return AuthResponseDTO.builder()
                .token(token)
                .username(usuario.getUsername())
                .email(usuario.getEmail())
                .role(usuario.getRole().name())
                .empresaId(usuario.getEmpresa().getId())
                .build();
    }
}
