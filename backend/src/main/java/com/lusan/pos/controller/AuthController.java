package com.lusan.pos.controller;

import com.lusan.pos.dto.LoginRequest;
import com.lusan.pos.dto.RegisterRequest;
import com.lusan.pos.entity.Usuario;
import com.lusan.pos.enums.UserRole;
import com.lusan.pos.repository.UsuarioRepository;
import com.lusan.pos.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "JWT authentication")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtService            jwtService;
    private final UserDetailsService    uds;
    private final UsuarioRepository     usuarioRepo;
    private final PasswordEncoder       passwordEncoder;

    @PostMapping("/login")
    @Operation(summary = "Login — returns JWT token")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req) {
        authManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
        var ud = uds.loadUserByUsername(req.getUsername());
        String token = jwtService.generateToken(ud);
        var user = usuarioRepo.findByUsername(req.getUsername()).orElseThrow();
        return ResponseEntity.ok(Map.of(
            "token",          token,
            "username",       user.getUsername(),
            "nombreCompleto", user.getNombreCompleto(),
            "rol",            user.getRol()
        ));
    }

    @PostMapping("/register")
    @Operation(summary = "Register new user (dev/admin only)")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        if (usuarioRepo.existsByUsername(req.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username taken"));
        }
        usuarioRepo.save(Usuario.builder()
            .username(req.getUsername())
            .passwordHash(passwordEncoder.encode(req.getPassword()))
            .nombreCompleto(req.getNombreCompleto())
            .rol(req.getRole() != null ? req.getRole() : UserRole.CAJERO)
            .build());
        return ResponseEntity.ok(Map.of("message", "User created: " + req.getUsername()));
    }

}
