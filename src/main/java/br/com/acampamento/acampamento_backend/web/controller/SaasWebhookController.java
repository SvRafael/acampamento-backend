package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.service.AssinaturaSaasService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/webhooks")
public class SaasWebhookController {

    private final AssinaturaSaasService assinaturaSaasService;

    @Value("${saas.webhook.token:}")
    private String webhookTokenEsperado;

    public SaasWebhookController(AssinaturaSaasService assinaturaSaasService) {
        this.assinaturaSaasService = assinaturaSaasService;
    }

    public record SaasWebhookPayload(
            UUID paroquiaId,
            String planoCodigo,
            CicloCobrancaSaas ciclo,
            String subscriptionId,
            String status
    ) {}

    public record WebhookResponse(boolean processado) {}

    @PostMapping("/saas-assinatura")
    public WebhookResponse receberWebhookAssinatura(
            @RequestHeader(value = "X-Webhook-Token", required = false) String tokenRecebido,
            @RequestBody SaasWebhookPayload payload
    ) {
        if (webhookTokenEsperado != null
                && !webhookTokenEsperado.isBlank()
                && !webhookTokenEsperado.equals(tokenRecebido)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token de webhook inválido.");
        }

        if (payload != null && payload.status() != null && (
                "PAID".equalsIgnoreCase(payload.status())
                || "CONFIRMED".equalsIgnoreCase(payload.status())
                || "ACTIVE".equalsIgnoreCase(payload.status())
        )) {
            assinaturaSaasService.ativarAssinatura(
                    payload.paroquiaId(),
                    payload.planoCodigo(),
                    payload.ciclo(),
                    payload.subscriptionId()
            );
        }

        return new WebhookResponse(true);
    }
}