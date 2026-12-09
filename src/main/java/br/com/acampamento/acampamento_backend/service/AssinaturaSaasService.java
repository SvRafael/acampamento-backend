package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import lombok.RequiredArgsConstructor;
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
            String urlFaturaGateway,
            StatusAssinaturaSaas statusAtualizado,
            Instant assinaturaValidaAte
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
        Paroquia paroquia = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        PlanoSaas plano = resolverPlano(req.planoCodigo());
        CicloCobrancaSaas ciclo = req.ciclo() != null ? req.ciclo() : CicloCobrancaSaas.ANUAL;
        BigDecimal valor = calcularValorPlano(plano, ciclo);
        String txId = "SAAS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        paroquia.setPlano(plano);
        paroquia.setCicloCobranca(ciclo);
        paroquia.setSaasSubscriptionId(txId);

        if (req.simularAprovacao()) {
            ativarAssinatura(paroquia.getId(), plano.name(), ciclo, txId);
        } else {
            paroquiaRepository.save(paroquia);
        }

        Paroquia atualizada = paroquiaRepository.findById(paroquia.getId()).orElseThrow();
        return new CheckoutAssinaturaResponse(
                txId,
                atualizada.getPlano() != null ? atualizada.getPlano().name() : plano.name(),
                atualizada.getCicloCobranca(),
                valor,
                "00020126580014BR.GOV.BCB.PIX0136assinatura@acampagestao.com.br5204000053039865802BR5913AcampaGestao6009SaoPaulo62070503***6304ABCD",
                "https://pagamento.acampagestao.com.br/fatura/" + txId,
                atualizada.getStatusAssinatura(),
                atualizada.getAssinaturaValidaAte()
        );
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