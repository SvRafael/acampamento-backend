package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.AuthService;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/paroquias-publicas")
    public ResponseEntity<List<ParoquiaPublicaDto>> listarParoquiasPublicas() {
        return ResponseEntity.ok(authService.listarParoquiasPublicas());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/onboarding")
    public ResponseEntity<AuthResponse> onboarding(@Valid @RequestBody OnboardingSaasRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.onboardingSaas(request));
    }
}