package br.com.acampamento.acampamento_backend.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TenantContext {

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
}