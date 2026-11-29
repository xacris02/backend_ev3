package com.creativamente.api.controller;

import com.creativamente.api.dto.AuthResponse;
import com.creativamente.api.dto.LoginRequest;
import com.creativamente.api.model.Usuario;
import com.creativamente.api.repository.UsuarioRepository;
import com.creativamente.api.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        String usernameNormalizado = request.username().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByUsername(usernameNormalizado).orElse(null);

        if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())
                || !passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Credenciales incorrectas. Intente nuevamente.");
        }

        return ResponseEntity.ok(construirRespuesta(usuario));
    }

    // Renovación de token: recibe un token AÚN vigente y entrega uno nuevo con la expiración reiniciada.
    // Un token vencido o manipulado no se puede renovar (hay que volver a iniciar sesión).
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token ausente");
        }

        try {
            String token = authHeader.substring(7);
            String username = jwtService.extraerUsername(token);
            Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

            if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())
                    || !jwtService.esTokenValido(token, usuario.getUsername())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token inválido o expirado");
            }
            return ResponseEntity.ok(construirRespuesta(usuario));
        } catch (Exception ex) {
            // Firma incorrecta, token malformado o expirado
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token inválido o expirado");
        }
    }

    private AuthResponse construirRespuesta(Usuario usuario) {
        String token = jwtService.generarToken(usuario.getUsername(), usuario.getRol().name());
        return new AuthResponse(
                token,
                usuario.getUsername(),
                usuario.getNombre(),
                usuario.getRol().name(),
                usuario.getVista()
        );
    }
}
