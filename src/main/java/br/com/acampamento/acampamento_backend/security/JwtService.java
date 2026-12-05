package br.com.acampamento.acampamento_backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String base64Secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs
    ) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.expirationMs = expirationMs;
    }

    public String gerarToken(TenantPrincipal principal) {
        Date agora = new Date();
        Date expiracao = new Date(agora.getTime() + expirationMs);

        return Jwts.builder()
                .subject(principal.usuarioId().toString())
                .claim("paroquiaId", principal.paroquiaId().toString())
                .claim("modalidadeCodigo", principal.modalidadeCodigo())
                .claim("email", principal.email())
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(signingKey)
                .compact();
    }

    public TenantPrincipal extrairPrincipal(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new TenantPrincipal(
                UUID.fromString(claims.getSubject()),
                UUID.fromString(claims.get("paroquiaId", String.class)),
                claims.get("modalidadeCodigo", String.class),
                claims.get("email", String.class)
        );
    }
}