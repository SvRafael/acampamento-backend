package br.com.acampamento.acampamento_backend.security;

import java.util.UUID;

public record TenantPrincipal(
        UUID usuarioId,
        UUID paroquiaId,
        String modalidadeCodigo,
        String email
) {}