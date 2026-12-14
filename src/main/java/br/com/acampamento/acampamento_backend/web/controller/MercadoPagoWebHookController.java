package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.repository.PagamentoOnlineRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.service.AssinaturaSaasService;
import br.com.acampamento.acampamento_backend.service.MercadoPagoGatewayService;
import br.com.acampamento.acampamento_backend.service.PagamentoOnlineService;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.WebhookPagamentoRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks/mercadopago")
public class MercadoPagoWebHookController {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoWebHookController.class);

    private final MercadoPagoGatewayService mercadoPagoService;
    private final AssinaturaSaasService assinaturaSaasService;
    private final PagamentoOnlineService pagamentoOnlineService;
    private final PagamentoOnlineRepository pagamentoOnlineRepository;
    private final ParoquiaRepository paroquiaRepository;

    public MercadoPagoWebHookController(
            MercadoPagoGatewayService mercadoPagoService,
            AssinaturaSaasService assinaturaSaasService,
            PagamentoOnlineService pagamentoOnlineService,
            PagamentoOnlineRepository pagamentoOnlineRepository,
            ParoquiaRepository paroquiaRepository
    ) {
        this.mercadoPagoService = mercadoPagoService;
        this.assinaturaSaasService = assinaturaSaasService;
        this.pagamentoOnlineService = pagamentoOnlineService;
        this.pagamentoOnlineRepository = pagamentoOnlineRepository;
        this.paroquiaRepository = paroquiaRepository;
    }

    public static class WebhookStatusResponse {
        private boolean received;
        private boolean processed;
        private boolean ignored;
        private String fluxo;
        private String detail;

        public WebhookStatusResponse() {
        }

        public static WebhookStatusResponse ignored(String detail) {
            WebhookStatusResponse r = new WebhookStatusResponse();
            r.ignored = true;
            r.detail = detail;
            return r;
        }

        public static WebhookStatusResponse processed(String fluxo) {
            WebhookStatusResponse r = new WebhookStatusResponse();
            r.processed = true;
            r.fluxo = fluxo;
            return r;
        }

        public static WebhookStatusResponse received() {
            WebhookStatusResponse r = new WebhookStatusResponse();
            r.received = true;
            return r;
        }

        public boolean isReceived() { return received; }
        public void setReceived(boolean received) { this.received = received; }
        public boolean isProcessed() { return processed; }
        public void setProcessed(boolean processed) { this.processed = processed; }
        public boolean isIgnored() { return ignored; }
        public void setIgnored(boolean ignored) { this.ignored = ignored; }
        public String getFluxo() { return fluxo; }
        public void setFluxo(String fluxo) { this.fluxo = fluxo; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
    }

    @PostMapping
    @Transactional
    public ResponseEntity<WebhookStatusResponse> receberNotificacaoMercadoPago(
            @RequestParam(value = "data.id", required = false) String dataIdQuery,
            @RequestParam(value = "id", required = false) String idQuery,
            @RequestParam(value = "type", required = false) String typeQuery,
            @RequestParam(value = "topic", required = false) String topicQuery,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        String paymentId = extrairPaymentId(dataIdQuery, idQuery, body);
        String tipo = typeQuery != null ? typeQuery : topicQuery;
        if (tipo == null && body != null && body.get("type") != null) {
            tipo = String.valueOf(body.get("type"));
        }

        if (paymentId == null || paymentId.isBlank()) {
            return ResponseEntity.ok(WebhookStatusResponse.ignored("sem_payment_id"));
        }

        if (tipo != null && !tipo.contains("payment")) {
            return ResponseEntity.ok(WebhookStatusResponse.ignored(tipo));
        }

        log.info("Webhook Mercado Pago recebido para paymentId={}", paymentId);

        // 1. Verifica se é uma transação de inscrição de campista/equipe já registrada pelo gatewayTxId
        var transacaoOpt = pagamentoOnlineRepository.findByGatewayTxId(paymentId);
        if (transacaoOpt.isPresent()) {
            Paroquia paroquia = transacaoOpt.get().getEdicao().getParoquia();
            String tokenParoquia = (paroquia.getApiToken() != null && !paroquia.getApiToken().isBlank())
                    ? paroquia.getApiToken()
                    : paroquia.getGatewayApiToken();

            if (tokenParoquia != null && !tokenParoquia.isBlank()) {
                var consulta = mercadoPagoService.consultarPagamento(tokenParoquia, paymentId);
                if ("approved".equalsIgnoreCase(consulta.status())) {
                    pagamentoOnlineService.processarWebhook(
                            new WebhookPagamentoRequest(paymentId, "APPROVED", "MERCADO_PAGO")
                    );
                }
            } else {
                log.warn("Paróquia {} sem token Mercado Pago configurado ao processar webhook {}", paroquia.getId(), paymentId);
            }
            return ResponseEntity.ok(WebhookStatusResponse.processed("INSCRICAO"));
        }

        // 2. Consulta com o token master do SaaS para identificar SAAS|... ou INSCRICAO|paroquiaId|txId
        if (mercadoPagoService.isSaasTokenConfigurado()) {
            try {
                var consultaSaas = mercadoPagoService.consultarPagamento(
                        mercadoPagoService.getSaasAccessToken(), paymentId
                );
                String ref = consultaSaas.externalReference();
                if ("approved".equalsIgnoreCase(consultaSaas.status()) && ref != null) {
                    if (ref.startsWith("SAAS|")) {
                        assinaturaSaasService.processarExternalReferenceSaas(ref, paymentId);
                        return ResponseEntity.ok(WebhookStatusResponse.processed("SAAS"));
                    } else if (ref.startsWith("INSCRICAO|")) {
                        processarInscricaoPorExternalReference(ref, paymentId);
                        return ResponseEntity.ok(WebhookStatusResponse.processed("INSCRICAO_REF"));
                    }
                }
            } catch (Exception ex) {
                log.warn("Pagamento {} não pertence à conta master SaaS: {}", paymentId, ex.getMessage());
            }
        }

        // 3. Varredura nas paróquias com token Mercado Pago configurado (ex.: Checkout Pro de inscrição)
        for (Paroquia paroquia : paroquiaRepository.findAll()) {
            String gw = paroquia.getGateway() != null ? paroquia.getGateway() : paroquia.getGatewayPagamento();
            String tk = paroquia.getApiToken() != null && !paroquia.getApiToken().isBlank()
                    ? paroquia.getApiToken()
                    : paroquia.getGatewayApiToken();

            if ("MERCADO_PAGO".equalsIgnoreCase(gw) && tk != null && !tk.isBlank()) {
                try {
                    var consulta = mercadoPagoService.consultarPagamento(tk, paymentId);
                    String ref = consulta.externalReference();
                    if ("approved".equalsIgnoreCase(consulta.status()) && ref != null && ref.startsWith("INSCRICAO|")) {
                        processarInscricaoPorExternalReference(ref, paymentId);
                        return ResponseEntity.ok(WebhookStatusResponse.processed("INSCRICAO_PAROQUIA"));
                    }
                } catch (Exception ignored) {
                }
            }
        }

        return ResponseEntity.ok(WebhookStatusResponse.received());
    }

    private void processarInscricaoPorExternalReference(String externalRef, String paymentId) {
        String[] partes = externalRef.split("\\|");
        if (partes.length >= 3) {
            String txIdOriginal = partes[2];
            pagamentoOnlineRepository.findByGatewayTxId(txIdOriginal).ifPresent(tx -> {
                tx.setGatewayTxId(paymentId);
                pagamentoOnlineRepository.save(tx);
                pagamentoOnlineService.processarWebhook(
                        new WebhookPagamentoRequest(paymentId, "APPROVED", "MERCADO_PAGO")
                );
            });
        }
    }

    @SuppressWarnings("unchecked")
    private String extrairPaymentId(String dataIdQuery, String idQuery, Map<String, Object> body) {
        if (dataIdQuery != null && !dataIdQuery.isBlank()) return dataIdQuery;
        if (body != null && body.get("data") instanceof Map) {
            Map<String, Object> dataMap = new LinkedHashMap<>((Map<String, Object>) body.get("data"));
            Object id = dataMap.get("id");
            if (id != null) return String.valueOf(id);
        }
        if (idQuery != null && !idQuery.isBlank()) return idQuery;
        if (body != null && body.get("id") != null) return String.valueOf(body.get("id"));
        return null;
    }
}