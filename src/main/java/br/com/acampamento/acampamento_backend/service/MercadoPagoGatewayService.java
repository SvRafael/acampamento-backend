package br.com.acampamento.acampamento_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MercadoPagoGatewayService {

    private final RestClient restClient;

    @Value("${app.webhook-base-url:}")
    private String webhookBaseUrl;

    @Value("${mercadopago.saas.access-token:}")
    private String saasAccessToken;

    public MercadoPagoGatewayService() {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.mercadopago.com")
                .build();
    }

    public record PixGeradoResult(
            String paymentId,
            String status,
            String pixCopiaECola,
            String qrCodeBase64,
            String ticketUrl
    ) {}

    public record CheckoutProResult(
            String preferenceId,
            String checkoutUrl
    ) {}

    public record ConsultaPagamentoResult(
            String paymentId,
            String status,
            String statusDetail,
            String externalReference
    ) {}

    public boolean isSaasTokenConfigurado() {
        return saasAccessToken != null && !saasAccessToken.isBlank();
    }

    public String getSaasAccessToken() {
        return saasAccessToken != null ? saasAccessToken.trim() : "";
    }

    private boolean isWebhookHttpsValido() {
        return webhookBaseUrl != null && webhookBaseUrl.trim().startsWith("https://");
    }

    private String montarNotificationUrl() {
        return webhookBaseUrl.trim().replaceAll("/+$", "") + "/api/webhooks/mercadopago";
    }

    public PixGeradoResult criarPagamentoPix(
            String accessToken,
            BigDecimal valor,
            String descricao,
            String externalReference,
            String emailPagador,
            String nomePagador
    ) {
        BigDecimal valorFormatado = valor.setScale(2, RoundingMode.HALF_UP);
        String emailValido = (emailPagador != null && emailPagador.contains("@"))
                ? emailPagador.trim()
                : "pagador@acampagestao.com.br";
        String primeiroNome = (nomePagador != null && !nomePagador.isBlank())
                ? nomePagador.trim().split("\\s+")[0]
                : "Inscrito";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transaction_amount", valorFormatado);
        body.put("description", descricao);
        body.put("payment_method_id", "pix");
        body.put("external_reference", externalReference);
        body.put("payer", Map.of(
                "email", emailValido,
                "first_name", primeiroNome
        ));

        if (isWebhookHttpsValido()) {
            body.put("notification_url", montarNotificationUrl());
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restClient.post()
                    .uri("/v1/payments")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken.trim())
                    .header("X-Idempotency-Key", UUID.randomUUID().toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            if (resp == null || resp.get("id") == null) {
                throw new IllegalStateException("Resposta vazia ao gerar cobrança Pix no Mercado Pago.");
            }

            String paymentId = String.valueOf(resp.get("id"));
            String status = resp.get("status") != null ? String.valueOf(resp.get("status")) : "pending";
            String pixCopiaECola = null;
            String qrCodeBase64 = null;
            String ticketUrl = null;

            if (resp.get("point_of_interaction") instanceof Map<?, ?> poi
                    && poi.get("transaction_data") instanceof Map<?, ?> txData) {
                if (txData.get("qr_code") != null) {
                    pixCopiaECola = String.valueOf(txData.get("qr_code"));
                }
                if (txData.get("qr_code_base64") != null) {
                    qrCodeBase64 = String.valueOf(txData.get("qr_code_base64"));
                }
                if (txData.get("ticket_url") != null) {
                    ticketUrl = String.valueOf(txData.get("ticket_url"));
                }
            }

            return new PixGeradoResult(paymentId, status, pixCopiaECola, qrCodeBase64, ticketUrl);
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Erro ao gerar Pix no Mercado Pago (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString()
            );
        }
    }

    public CheckoutProResult criarPreferenciaCheckoutPro(
            String accessToken,
            BigDecimal valor,
            String descricao,
            String externalReference,
            Integer maxParcelas,
            String urlRetorno
    ) {
        BigDecimal valorFormatado = valor.setScale(2, RoundingMode.HALF_UP);
        int parcelasPermitidas = (maxParcelas != null && maxParcelas >= 1 && maxParcelas <= 12) ? maxParcelas : 6;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", List.of(Map.of(
                "title", descricao,
                "quantity", 1,
                "currency_id", "BRL",
                "unit_price", valorFormatado
        )));
        body.put("external_reference", externalReference);
        body.put("payment_methods", Map.of(
                "installments", parcelasPermitidas,
                "excluded_payment_types", List.of(Map.of("id", "ticket"))
        ));
        body.put("back_urls", Map.of(
                "success", urlRetorno,
                "failure", urlRetorno,
                "pending", urlRetorno
        ));

        if (urlRetorno != null && urlRetorno.startsWith("https://")) {
            body.put("auto_return", "approved");
        }

        if (isWebhookHttpsValido()) {
            body.put("notification_url", montarNotificationUrl());
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restClient.post()
                    .uri("/checkout/preferences")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            if (resp == null || resp.get("id") == null) {
                throw new IllegalStateException("Resposta vazia ao gerar Checkout Pro no Mercado Pago.");
            }

            String preferenceId = String.valueOf(resp.get("id"));
            boolean isSandbox = accessToken.trim().startsWith("TEST-");
            Object urlEscolhida = isSandbox && resp.get("sandbox_init_point") != null
                    ? resp.get("sandbox_init_point")
                    : resp.get("init_point");

            if (urlEscolhida == null) {
                throw new IllegalStateException("URL de checkout não retornada pelo Mercado Pago.");
            }

            return new CheckoutProResult(preferenceId, String.valueOf(urlEscolhida));
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Erro ao criar Checkout Pro no Mercado Pago (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString()
            );
        }
    }

    public ConsultaPagamentoResult consultarPagamento(String accessToken, String paymentId) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restClient.get()
                    .uri("/v1/payments/{id}", paymentId.trim())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken.trim())
                    .retrieve()
                    .body(Map.class);

            if (resp == null) {
                return new ConsultaPagamentoResult(paymentId, "pending", null, null);
            }

            String status = resp.get("status") != null ? String.valueOf(resp.get("status")) : "pending";
            String statusDetail = resp.get("status_detail") != null ? String.valueOf(resp.get("status_detail")) : null;
            String externalRef = resp.get("external_reference") != null ? String.valueOf(resp.get("external_reference")) : null;

            return new ConsultaPagamentoResult(paymentId, status, statusDetail, externalRef);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                return new ConsultaPagamentoResult(paymentId, "pending", "not_found", null);
            }
            throw new IllegalStateException(
                    "Erro ao consultar pagamento no Mercado Pago (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString()
            );
        }
    }
}