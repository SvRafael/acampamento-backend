package br.com.acampamento.acampamento_backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class TenantContext {

    private final Set<String> superAdminEmails;

    public TenantContext(
            @Value("${app.super-admin.emails:rafael@gmail.com}") String emailsConfig
    ) {
        this.superAdminEmails = Arrays.stream(emailsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    public TenantPrincipal getPrincipalAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof TenantPrincipal principal)) {
            throw new AccessDeniedException("Sessão não autenticada ou contexto de paróquia ausente.");
        }
        return principal;
    }

    public UUID getParoquiaId() {
        return getPrincipalAtual().paroquiaId();
    }

    public String getModalidadeCodigo() {
        return getPrincipalAtual().modalidadeCodigo();
    }

    public boolean isSuperAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof TenantPrincipal principal)) {
            return false;
        }
        String email = principal.email() != null ? principal.email().trim().toLowerCase() : "";
        return !email.isEmpty() && superAdminEmails.contains(email);
    }

    public void exigirSuperAdmin() {
        if (!isSuperAdmin()) {
            throw new AccessDeniedException("Acesso restrito ao administrador master da plataforma.");
        }
    }

    public boolean isDirecaoGeral() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof TenantPrincipal)) {
            return false;
        }
        var authorities = auth.getAuthorities();
        if (authorities == null || authorities.isEmpty()) {
            return true;
        }
        boolean perfilRestrito = authorities.stream().anyMatch(a -> {
            String role = a.getAuthority() != null ? a.getAuthority().toUpperCase() : "";
            return role.contains("SECRETARIA") || role.contains("ENFERMARIA") || role.contains("EQUIPE");
        });
        return !perfilRestrito;
    }
}