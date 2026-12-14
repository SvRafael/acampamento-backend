package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssinaturaSaasService {

    private final ParoquiaRepository paroquiaRepository;
    private final TenantContext tenantContext;
    private final MercadoPagoGatewayService mercadoPagoService;

    @Value("${app.public-frontend-url:http://localhost:5173}")
    private String publicFrontendUrl;

    public record CheckoutAssinaturaRequest(
            String planoCodigo,          // FRENTE_UNICA | PAROQUIA_COMPLETA | REDE_FORANIA
            CicloCobrancaSaas ciclo,     // MENSAL | ANUAL
            String formaPagamento,       // PIX | CARTAO_CREDITO
            boolean simularAprovacao
    ) {}

    public record CheckoutAssinaturaResponse(
            String checkoutTxId,
            String planoCodigo,
            CicloCobrancaSaas ciclo,
            BigDecimal valorCobrado,
            String pixCopiaECola,
            String qrCodeBase64,
            String urlFaturaGateway,
            String statusAtualizado,
            Instant assinaturaValidaAte,
            boolean integracaoReal
    ) {}

    public BigDecimal calcularValorPlano(PlanoSaas plano, CicloCobrancaSaas ciclo) {
        boolean anual = ciclo == CicloCobrancaSaas.ANUAL;
        return switch (plano.name()) {
            case "FRENTE_UNICA" -> anual ? new BigDecimal("948.00") : new BigDecimal("99.00");
            case "REDE_FORANIA" -> anual ? new BigDecimal("4548.00") : new BigDecimal("469.00");
            default -> anual ? new BigDecimal("2268.00") : new BigDecimal("239.00");
        };
    }

    @Transactional
    public CheckoutAssinaturaResponse iniciarAssinatura(CheckoutAssinaturaRequest req) {
        if (!mercadoPagoService.isSaasTokenConfigurado()) {
            throw new IllegalStateException(
                    "Access Token do Mercado Pago do SaaS não configurado em mercadopago.saas.access-token no application.properties."
            );
        }

        Paroquia paroquia = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        PlanoSaas plano = resolverPlano(req.planoCodigo());
        CicloCobrancaSaas ciclo = req.ciclo() != null ? req.ciclo() : CicloCobrancaSaas.ANUAL;
        BigDecimal valor = calcularValorPlano(plano, ciclo);
        String externalRef = "SAAS|" + paroquia.getId() + "|" + plano.name() + "|" + ciclo.name();

        String tokenMaster = mercadoPagoService.getSaasAccessToken();
        String forma = req.formaPagamento() != null ? req.formaPagamento().trim().toUpperCase() : "PIX";
        String descricao = "AcampaGestão - Plano " + plano.name() + " (" + ciclo.name() + ") - " + paroquia.getNome();

        if ("CARTAO_CREDITO".equals(forma)) {
            String urlRetorno = publicFrontendUrl.replaceAll("/+$", "") + "/app/configuracoes?aba=assinatura";
            var pref = mercadoPagoService.criarPreferenciaCheckoutPro(
                    tokenMaster,
                    valor,
                    descricao,
                    externalRef,
                    ciclo == CicloCobrancaSaas.ANUAL ? 12 : 1,
                    urlRetorno
            );
            paroquia.setSaasSubscriptionId(pref.preferenceId());
            paroquiaRepository.save(paroquia);

            return new CheckoutAssinaturaResponse(
                    pref.preferenceId(),
                    plano.name(),
                    ciclo,
                    valor,
                    null,
                    null,
                    pref.checkoutUrl(),
                    "PENDENTE",
                    paroquia.getAssinaturaValidaAte(),
                    true
            );
        } else {
            String emailPagador = tenantContext.getPrincipalAtual().email();
            var pix = mercadoPagoService.criarPagamentoPix(
                    tokenMaster,
                    valor,
                    descricao,
                    externalRef,
                    emailPagador,
                    paroquia.getNome()
            );
            paroquia.setSaasSubscriptionId(pix.paymentId());
            paroquiaRepository.save(paroquia);

            return new CheckoutAssinaturaResponse(
                    pix.paymentId(),
                    plano.name(),
                    ciclo,
                    valor,
                    pix.pixCopiaECola(),
                    pix.qrCodeBase64(),
                    pix.ticketUrl(),
                    "PENDENTE",
                    paroquia.getAssinaturaValidaAte(),
                    true
            );
        }
    }

    @Transactional
    public boolean verificarStatusPagamentoSaasNoGateway(String paymentId) {
        if (!mercadoPagoService.isSaasTokenConfigurado() || paymentId == null || paymentId.isBlank()) {
            return false;
        }
        // Se for um paymentId numérico (Pix / pagamento direto), consulta pelo ID no Mercado Pago
        if (paymentId.trim().matches("\\d+")) {
            var consulta = mercadoPagoService.consultarPagamento(mercadoPagoService.getSaasAccessToken(), paymentId.trim());
            if ("approved".equalsIgnoreCase(consulta.status())) {
                processarExternalReferenceSaas(consulta.externalReference(), consulta.paymentId());
                return true;
            }
            return false;
        }
        // Se for um preferenceId (Checkout Pro), verifica se o webhook já ativou a paróquia
        Paroquia paroquia = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));
        return paroquia.getStatusAssinatura() == StatusAssinaturaSaas.ATIVA;
    }

    @Transactional
    public void processarExternalReferenceSaas(String externalReference, String paymentId) {
        if (externalReference == null || !externalReference.startsWith("SAAS|")) {
            return;
        }
        String[] partes = externalReference.split("\\|");
        if (partes.length < 4) return;

        UUID paroquiaId = UUID.fromString(partes[1]);
        String planoCodigo = partes[2];
        CicloCobrancaSaas ciclo = CicloCobrancaSaas.valueOf(partes[3]);
        ativarAssinatura(paroquiaId, planoCodigo, ciclo, paymentId);
    }

    @Transactional
    public void ativarAssinatura(UUID paroquiaId, String planoCodigo, CicloCobrancaSaas ciclo, String subscriptionId) {
        Paroquia paroquia = paroquiaRepository.findById(paroquiaId)
                .orElseThrow(() -> new IllegalArgumentException("Paróquia não encontrada no webhook."));

        PlanoSaas plano = resolverPlano(planoCodigo);
        CicloCobrancaSaas cicloEfetivo = ciclo != null ? ciclo : CicloCobrancaSaas.ANUAL;
        int diasVigencia = (cicloEfetivo == CicloCobrancaSaas.ANUAL) ? 365 : 30;

        Instant base = (paroquia.getAssinaturaValidaAte() != null && paroquia.getAssinaturaValidaAte().isAfter(Instant.now()))
                ? paroquia.getAssinaturaValidaAte()
                : Instant.now();

        paroquia.setPlano(plano);
        paroquia.setLimiteFrentes(plano.getLimiteFrentes());
        paroquia.setCicloCobranca(cicloEfetivo);
        paroquia.setStatusAssinatura(StatusAssinaturaSaas.ATIVA);
        paroquia.setAssinaturaValidaAte(base.plus(diasVigencia, ChronoUnit.DAYS));
        if (subscriptionId != null && !subscriptionId.isBlank()) {
            paroquia.setSaasSubscriptionId(subscriptionId);
        }

        paroquiaRepository.save(paroquia);
    }

    public PlanoSaas resolverPlano(String planoCodigo) {
        if (planoCodigo == null || planoCodigo.isBlank()) {
            return PlanoSaas.PAROQUIA_COMPLETA;
        }
        try {
            return PlanoSaas.valueOf(planoCodigo.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Plano SaaS inválido: " + planoCodigo);
        }
    }
}