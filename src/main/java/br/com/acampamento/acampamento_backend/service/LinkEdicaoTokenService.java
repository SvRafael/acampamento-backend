package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.util.CpfUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Set;

@Service
public class LinkEdicaoTokenService {

    private static final Set<String> PREPOSICOES = Set.of("da", "de", "do", "das", "dos", "e");

    @Value("${app.jwt.secret:${jwt.secret:AcampaGestaoHmacSecretKey2026}}")
    private String secretKey;

    public String gerarTokenCpf(String cpf) {
        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) {
            throw new IllegalArgumentException("CPF inválido para geração de link.");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(
                    secretKey.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            mac.init(keySpec);
            byte[] hash = mac.doFinal(("PASSAPORTE_EDIT:" + cpfLimpo).getBytes(StandardCharsets.UTF_8));
            String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            return encoded.substring(0, Math.min(24, encoded.length()));
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao assinar token de atualização.", e);
        }
    }

    public boolean validarTokenCpf(String cpf, String token) {
        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11 || token == null || token.isBlank()) {
            return false;
        }
        String esperado = gerarTokenCpf(cpfLimpo);
        return MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8),
                token.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String mascararNome(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) return "***";
        String[] partes = nomeCompleto.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            if (i > 0) sb.append(' ');
            String parte = partes[i];
            if (PREPOSICOES.contains(parte.toLowerCase())) {
                sb.append(parte);
            } else if (parte.length() <= 2) {
                sb.append(parte.charAt(0)).append("***");
            } else {
                sb.append(parte, 0, 2).append("***");
            }
        }
        return sb.toString();
    }

    public String mascararCpf(String cpf) {
        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) return "***.***.***-**";
        return "***." + cpfLimpo.substring(3, 6) + "." + cpfLimpo.substring(6, 9) + "-**";
    }
}