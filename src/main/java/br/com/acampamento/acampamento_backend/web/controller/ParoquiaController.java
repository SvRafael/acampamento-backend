package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.service.AssinaturaSaasService;
import br.com.acampamento.acampamento_backend.service.AssinaturaSaasService.CheckoutAssinaturaRequest;
import br.com.acampamento.acampamento_backend.service.AssinaturaSaasService.CheckoutAssinaturaResponse;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ConfigRecebimentoRequest;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ModalidadeResumoDto;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.UpgradePlanoRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/paroquia")
@RequiredArgsConstructor
public class ParoquiaController {

    private final ParoquiaRepository paroquiaRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final AssinaturaSaasService assinaturaSaasService;
    private final TenantContext tenantContext;

    public record ParoquiaDetalheResponse(
            UUID id,
            String nome,
            String cidade,
            PlanoSaas plano,
            Integer limiteFrentes,
            List<ModalidadeResumoDto> frentes,
            StatusAssinaturaSaas statusAssinatura,
            CicloCobrancaSaas cicloCobranca,
            Instant trialInicioEm,
            Instant trialExpiraEm,
            long diasRestantesTrial,
            Instant assinaturaValidaAte,
            boolean acessoEscritaLiberado,
            String gateway,
            String chavePix,
            String apiToken,
            Integer maxParcelasCartao,
            Boolean repassarTaxaCartao
    ) {}

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ParoquiaDetalheResponse obterMinhaParoquia() {
        Paroquia par = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));
        return toDetalheResponse(par);
    }

    @PostMapping("/assinatura/checkout")
    public CheckoutAssinaturaResponse iniciarCheckoutSaas(@RequestBody CheckoutAssinaturaRequest req) {
        return assinaturaSaasService.iniciarAssinatura(req);
    }

    @PostMapping("/upgrade-plano")
    @Transactional
    public ParoquiaDetalheResponse upgradePlano(@RequestBody UpgradePlanoRequest req) {
        Paroquia par = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        PlanoSaas novoPlano = req.novoPlano() != null ? req.novoPlano() : PlanoSaas.PAROQUIA_COMPLETA;
        par.setPlano(novoPlano);
        par.setLimiteFrentes(novoPlano.getLimiteFrentes());
        Paroquia salva = paroquiaRepository.save(par);
        return toDetalheResponse(salva);
    }

    public record AtualizarRecebimentoRequest(
            String gateway,
            String gatewayPagamento,
            String chavePix,
            String apiToken,
            String gatewayApiToken,
            Integer maxParcelasCartao,
            Boolean repassarTaxaCartao
    ) {}

    @PutMapping("/recebimento")
    @Transactional
    public ParoquiaDetalheResponse atualizarRecebimento(@RequestBody AtualizarRecebimentoRequest req) {
        Paroquia paroquia = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        String gw = (req.gateway() != null && !req.gateway().isBlank())
                ? req.gateway()
                : req.gatewayPagamento();

        String token = (req.apiToken() != null && !req.apiToken().isBlank())
                ? req.apiToken()
                : req.gatewayApiToken();

        if (gw != null && !gw.isBlank()) {
            paroquia.setGateway(gw.trim().toUpperCase());
        }
        if (req.chavePix() != null) {
            paroquia.setChavePix(req.chavePix().trim());
        }
        if (token != null) {
            paroquia.setApiToken(token.trim());
        }
        if (req.maxParcelasCartao() != null) {
            paroquia.setMaxParcelasCartao(req.maxParcelasCartao());
        }
        if (req.repassarTaxaCartao() != null) {
            paroquia.setRepassarTaxaCartao(req.repassarTaxaCartao());
        }

        Paroquia salva = paroquiaRepository.save(paroquia);
        return toDetalheResponse(salva);
    }

    @PostMapping("/assinatura/verificar/{paymentId}")
    public java.util.Map<String, Object> verificarAssinaturaPago(@PathVariable String paymentId) {
        boolean aprovado = assinaturaSaasService.verificarStatusPagamentoSaasNoGateway(paymentId);
        return java.util.Map.of("aprovado", aprovado);
    }

    private ParoquiaDetalheResponse toDetalheResponse(Paroquia par) {
        List<ModalidadeResumoDto> frentes = modalidadeRepository
                .findByParoquiaIdOrderByCriadoEmAsc(par.getId()).stream()
                .map(m -> new ModalidadeResumoDto(
                        m.getId(), m.getCodigo(), m.getLabel(), m.getRequisitoCodigo(), m.getDescricao()
                ))
                .toList();

        return new ParoquiaDetalheResponse(
                par.getId(),
                par.getNome(),
                par.getCidade(),
                par.getPlano(),
                par.getLimiteFrentes(),
                frentes,
                par.getStatusAssinatura(),
                par.getCicloCobranca(),
                par.getTrialInicioEm(),
                par.getTrialExpiraEm(),
                par.getDiasRestantesTrial(),
                par.getAssinaturaValidaAte(),
                par.isAcessoEscritaLiberado(),
                par.getGateway(),
                par.getChavePix(),
                par.getApiToken(),
                par.getMaxParcelasCartao(),
                par.getRepassarTaxaCartao()
        );
    }
}