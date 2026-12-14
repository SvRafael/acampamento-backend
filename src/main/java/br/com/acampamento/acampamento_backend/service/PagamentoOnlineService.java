package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.*;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.enums.StatusTransacaoOnline;
import br.com.acampamento.acampamento_backend.domain.enums.TipoInscricaoPagamento;
import br.com.acampamento.acampamento_backend.domain.repository.*;
import br.com.acampamento.acampamento_backend.util.CpfUtils;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PagamentoOnlineService {

    private final EdicaoRepository edicaoRepository;
    private final PessoaRepository pessoaRepository;
    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final CampistaRepository campistaRepository;
    private final EquipeConfigRepository equipeConfigRepository;
    private final PagamentoOnlineRepository pagamentoOnlineRepository;
    private final MercadoPagoGatewayService mercadoPagoService;

    @Value("${app.public-frontend-url:http://localhost:5173}")
    private String publicFrontendUrl;

    @Transactional(readOnly = true)
    public List<ItemInscricaoPagamentoDto> consultarInscricoesPorCpf(UUID edicaoId, String cpf) {
        Edicao edicao = edicaoRepository.findById(edicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada."));

        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) {
            return List.of();
        }

        List<ItemInscricaoPagamentoDto> resultados = new ArrayList<>();

        pessoaRepository.findByCpf(cpfLimpo).ifPresent(pessoa ->
                inscricaoEquipeRepository.findByEdicaoIdAndPessoaId(edicao.getId(), pessoa.getId())
                        .ifPresent(ie -> {
                            BigDecimal total = ie.recalcularValorTotalDevido();
                            BigDecimal pago = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
                            BigDecimal restante = total.subtract(pago).max(BigDecimal.ZERO);

                            String detalheEquipe = "Aguardando divisão de equipe";
                            if (ie.getEquipeAlocada() != null && !ie.getEquipeAlocada().isBlank()) {
                                detalheEquipe = equipeConfigRepository
                                        .findByParoquiaIdAndModalidadeCodigoAndCodigo(
                                                edicao.getParoquia().getId(),
                                                edicao.getModalidadeCodigo(),
                                                ie.getEquipeAlocada())
                                        .map(EquipeConfig::getNome)
                                        .orElse(ie.getEquipeAlocada());
                            }

                            List<String> camisetasEscolhidas = new ArrayList<>();
                            if (InscricaoEquipe.comprouCamiseta(ie.getTamanhoCamisetaTema())) {
                                camisetasEscolhidas.add("Camiseta Tema (" + ie.getTamanhoCamisetaTema() + ")");
                            }
                            if (InscricaoEquipe.comprouCamiseta(ie.getTamanhoCamisetaServir())) {
                                camisetasEscolhidas.add("Camiseta Servir (" + ie.getTamanhoCamisetaServir() + ")");
                            }
                            if (!camisetasEscolhidas.isEmpty()) {
                                detalheEquipe = detalheEquipe + " • " + String.join(", ", camisetasEscolhidas);
                            }

                            String isencao = ie.getTipoIsencao() != null ? ie.getTipoIsencao().trim().toUpperCase() : "NENHUMA";
                            if (!"NENHUMA".equals(isencao)) {
                                detalheEquipe = detalheEquipe + " • Isenção aplicada";
                            }

                            resultados.add(new ItemInscricaoPagamentoDto(
                                    ie.getId(),
                                    TipoInscricaoPagamento.EQUIPE,
                                    "Equipe de Trabalho",
                                    detalheEquipe,
                                    CpfUtils.mascararNomeLgpd(pessoa.getNomeCompleto()),
                                    CpfUtils.formatarCpf(pessoa.getCpf()),
                                    total,
                                    pago,
                                    restante,
                                    calcularStatusPagamento(pago, total, isencao)
                            ));
                        })
        );

        campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId()).stream()
                .filter(c -> cpfLimpo.equals(CpfUtils.limparDigitos(c.getCpf())))
                .forEach(cmp -> {
                    String isencao = cmp.getTipoIsencao() != null ? cmp.getTipoIsencao().trim().toUpperCase() : "NENHUMA";
                    BigDecimal total = calcularTaxaEfetivaCampista(edicao, cmp);
                    BigDecimal pago = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
                    BigDecimal restante = total.subtract(pago).max(BigDecimal.ZERO);

                    resultados.add(new ItemInscricaoPagamentoDto(
                            cmp.getId(),
                            TipoInscricaoPagamento.CAMPISTA,
                            "Campista (Inscrição #" + cmp.getNumeroInscricao() + ")",
                            !"NENHUMA".equals(isencao) ? "Participante / Campista • Isenção aplicada" : "Participante / Campista",
                            CpfUtils.mascararNomeLgpd(cmp.getNomeCompleto()),
                            CpfUtils.formatarCpf(cmp.getCpf()),
                            total,
                            pago,
                            restante,
                            calcularStatusPagamento(pago, total, isencao)
                    ));
                });

        return resultados;
    }

@Transactional
    public ComprovantePagamentoResponse criarPagamentoPublico(UUID edicaoId, CriarPagamentoPublicoRequest req) {
        Edicao edicao = edicaoRepository.findById(edicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada."));

        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Os pagamentos online para esta edição já foram encerrados.");
        }

        Paroquia paroquia = edicao.getParoquia();
        String gateway = paroquia.getGateway() != null && !paroquia.getGateway().isBlank()
                ? paroquia.getGateway()
                : paroquia.getGatewayPagamento();

        String tokenParoquia = paroquia.getApiToken() != null && !paroquia.getApiToken().isBlank()
                ? paroquia.getApiToken()
                : paroquia.getGatewayApiToken();

        if (!"MERCADO_PAGO".equalsIgnoreCase(gateway) || tokenParoquia == null || tokenParoquia.isBlank()) {
            throw new IllegalStateException(
                    "Pagamento online indisponível: configure o Mercado Pago e o Access Token em Configurações > Recebimento da Paróquia."
            );
        }

        String txId = "TX-" + UUID.randomUUID();
        String nsu = "NSU-" + String.valueOf(System.currentTimeMillis()).substring(5);
        BigDecimal valorCobrado = req.valorCobradoTotal() != null ? req.valorCobradoTotal() : req.valorLiquidoPago();

        PagamentoOnline transacao = PagamentoOnline.builder()
                .edicao(edicao)
                .tipoInscricao(req.tipoInscricao())
                .registroId(req.registroId())
                .gateway("MERCADO_PAGO")
                .gatewayTxId(txId)
                .protocoloNsu(nsu)
                .formaPagamento(req.formaPagamento().toUpperCase())
                .parcelas(req.parcelas() != null && req.parcelas() > 0 ? req.parcelas() : 1)
                .valorLiquidoParoquia(req.valorLiquidoPago())
                .valorCobradoPagador(valorCobrado)
                .status(StatusTransacaoOnline.AGUARDANDO)
                .build();

        transacao = pagamentoOnlineRepository.save(transacao);

        String externalRef = "INSCRICAO|" + paroquia.getId() + "|" + transacao.getGatewayTxId();
        String descricao = edicao.getNome() + " - " + req.tipoInscricao().name();
        String forma = req.formaPagamento().trim().toUpperCase();

        if ("CARTAO_CREDITO".equals(forma)) {
            String urlRetorno = publicFrontendUrl.replaceAll("/+$", "") + "/pagamento/" + edicao.getId();
            var pref = mercadoPagoService.criarPreferenciaCheckoutPro(
                    tokenParoquia,
                    valorCobrado,
                    descricao,
                    externalRef,
                    paroquia.getMaxParcelasCartao(),
                    urlRetorno
            );
            transacao.setProtocoloNsu(pref.preferenceId());
            pagamentoOnlineRepository.save(transacao);

            SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(edicao, req.tipoInscricao(), req.registroId());
            return montarComprovante(transacao, saldoAtual, null, null, pref.checkoutUrl(), true);
        } else {
            var pix = mercadoPagoService.criarPagamentoPix(
                    tokenParoquia,
                    valorCobrado,
                    descricao,
                    externalRef,
                    "inscrito@acampagestao.com.br",
                    "Inscrito " + edicao.getNome()
            );
            transacao.setGatewayTxId(pix.paymentId());
            pagamentoOnlineRepository.save(transacao);

            SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(edicao, req.tipoInscricao(), req.registroId());
            return montarComprovante(transacao, saldoAtual, pix.pixCopiaECola(), pix.qrCodeBase64(), pix.ticketUrl(), true);
        }
    }

    @Transactional
    public ComprovantePagamentoResponse consultarEConfirmarNoGateway(UUID edicaoId, String gatewayTxId) {
        PagamentoOnline transacao = pagamentoOnlineRepository.findByGatewayTxId(gatewayTxId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Transação não encontrada."));

        if (transacao.getStatus() == StatusTransacaoOnline.CONFIRMADO) {
            SaldoAtualizadoDto saldo = consultarSaldoRegistro(
                    transacao.getEdicao(), transacao.getTipoInscricao(), transacao.getRegistroId()
            );
            return montarComprovante(transacao, saldo, null, null, null, true);
        }

        Paroquia paroquia = transacao.getEdicao().getParoquia();
        String gateway = paroquia.getGateway() != null && !paroquia.getGateway().isBlank()
                ? paroquia.getGateway()
                : paroquia.getGatewayPagamento();
        String tokenParoquia = paroquia.getApiToken() != null && !paroquia.getApiToken().isBlank()
                ? paroquia.getApiToken()
                : paroquia.getGatewayApiToken();

        if ("MERCADO_PAGO".equalsIgnoreCase(gateway) && tokenParoquia != null && !tokenParoquia.isBlank()) {
            var consulta = mercadoPagoService.consultarPagamento(tokenParoquia, transacao.getGatewayTxId());
            if ("approved".equalsIgnoreCase(consulta.status())) {
                return efetivarBaixaTransacao(transacao);
            }
        }

        boolean usarMercadoPagoReal = "MERCADO_PAGO".equalsIgnoreCase(gateway)
                && tokenParoquia != null
                && !tokenParoquia.isBlank();

        SaldoAtualizadoDto saldo = consultarSaldoRegistro(
                transacao.getEdicao(), transacao.getTipoInscricao(), transacao.getRegistroId()
        );
        return montarComprovante(transacao, saldo, null, null, null, true);
    }

    @Transactional
    public ComprovantePagamentoResponse processarWebhook(WebhookPagamentoRequest req) {
        PagamentoOnline transacao = pagamentoOnlineRepository.findByGatewayTxId(req.gatewayTxId().trim())
                .orElseThrow(() -> new IllegalArgumentException("Transação não localizada para gatewayTxId: " + req.gatewayTxId()));

        if (transacao.getStatus() == StatusTransacaoOnline.CONFIRMADO) {
            SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(
                    transacao.getEdicao(), transacao.getTipoInscricao(), transacao.getRegistroId()
            );
            return montarComprovante(transacao, saldoAtual, null, null, null, false);
        }

        String statusUpper = req.status().trim().toUpperCase();
        if (List.of("CONFIRMED", "PAID", "RECEIVED", "CONFIRMADO", "APPROVED").contains(statusUpper)) {
            return efetivarBaixaTransacao(transacao);
        }

        if (List.of("CANCELLED", "CANCELED", "CANCELADO").contains(statusUpper)) {
            transacao.setStatus(StatusTransacaoOnline.CANCELADO);
            pagamentoOnlineRepository.save(transacao);
        } else if (List.of("REFUNDED", "ESTORNADO").contains(statusUpper)) {
            transacao.setStatus(StatusTransacaoOnline.ESTORNADO);
            pagamentoOnlineRepository.save(transacao);
        }

        SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(
                transacao.getEdicao(), transacao.getTipoInscricao(), transacao.getRegistroId()
        );
        return montarComprovante(transacao, saldoAtual, null, null, null, false);
    }

    private record SaldoAtualizadoDto(BigDecimal novoValorPago, BigDecimal saldoRestante, String statusAtualizado) {}

    private ComprovantePagamentoResponse efetivarBaixaTransacao(PagamentoOnline transacao) {
        Edicao edicao = transacao.getEdicao();
        BigDecimal valorAdd = transacao.getValorLiquidoParoquia();
        SaldoAtualizadoDto saldo;

        if (transacao.getTipoInscricao() == TipoInscricaoPagamento.EQUIPE) {
            InscricaoEquipe ie = inscricaoEquipeRepository.findById(transacao.getRegistroId())
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de equipe não encontrada."));

            BigDecimal totalTaxa = ie.recalcularValorTotalDevido();
            BigDecimal atual = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
            BigDecimal novoPago = atual.add(valorAdd).min(totalTaxa);

            ie.setValorPago(novoPago);
            inscricaoEquipeRepository.save(ie);

            BigDecimal restante = totalTaxa.subtract(novoPago).max(BigDecimal.ZERO);
            saldo = new SaldoAtualizadoDto(novoPago, restante, calcularStatusPagamento(novoPago, totalTaxa, ie.getTipoIsencao()));
        } else {
            Campista cmp = campistaRepository.findById(transacao.getRegistroId())
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de campista não encontrada."));

            BigDecimal totalTaxa = calcularTaxaEfetivaCampista(edicao, cmp);
            BigDecimal atual = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
            BigDecimal novoPago = atual.add(valorAdd).min(totalTaxa);

            cmp.setValorPago(novoPago);
            campistaRepository.save(cmp);

            BigDecimal restante = totalTaxa.subtract(novoPago).max(BigDecimal.ZERO);
            saldo = new SaldoAtualizadoDto(novoPago, restante, calcularStatusPagamento(novoPago, totalTaxa, cmp.getTipoIsencao()));
        }

        transacao.setStatus(StatusTransacaoOnline.CONFIRMADO);
        transacao.setConfirmadoEm(Instant.now());
        pagamentoOnlineRepository.save(transacao);

        return montarComprovante(transacao, saldo, null, null, null, false);
    }

    private SaldoAtualizadoDto consultarSaldoRegistro(Edicao edicao, TipoInscricaoPagamento tipo, UUID registroId) {
        if (tipo == TipoInscricaoPagamento.EQUIPE) {
            InscricaoEquipe ie = inscricaoEquipeRepository.findById(registroId)
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de equipe não encontrada."));
            BigDecimal total = ie.recalcularValorTotalDevido();
            BigDecimal pago = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
            return new SaldoAtualizadoDto(pago, total.subtract(pago).max(BigDecimal.ZERO), calcularStatusPagamento(pago, total, ie.getTipoIsencao()));
        } else {
            Campista cmp = campistaRepository.findById(registroId)
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de campista não encontrada."));
            BigDecimal total = calcularTaxaEfetivaCampista(edicao, cmp);
            BigDecimal pago = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
            return new SaldoAtualizadoDto(pago, total.subtract(pago).max(BigDecimal.ZERO), calcularStatusPagamento(pago, total, cmp.getTipoIsencao()));
        }
    }

    private BigDecimal calcularTaxaEfetivaCampista(Edicao edicao, Campista cmp) {
        String isencao = cmp.getTipoIsencao() != null ? cmp.getTipoIsencao().trim().toUpperCase() : "NENHUMA";
        if ("TAXA".equals(isencao) || "AMBOS".equals(isencao)) {
            return BigDecimal.ZERO;
        }
        return edicao.getTaxaCampista() != null ? edicao.getTaxaCampista() : BigDecimal.ZERO;
    }

    private ComprovantePagamentoResponse montarComprovante(
            PagamentoOnline t,
            SaldoAtualizadoDto saldo,
            String pixCopiaECola,
            String qrCodeBase64,
            String urlCheckoutGateway,
            boolean integracaoReal
    ) {
        return new ComprovantePagamentoResponse(
                t.getId(),
                t.getGatewayTxId(),
                t.getProtocoloNsu(),
                t.getEdicao().getId(),
                t.getTipoInscricao(),
                t.getRegistroId(),
                t.getStatus(),
                t.getConfirmadoEm() != null ? t.getConfirmadoEm() : t.getCriadoEm(),
                t.getValorLiquidoParoquia(),
                t.getValorCobradoPagador(),
                t.getFormaPagamento(),
                t.getParcelas(),
                saldo.novoValorPago(),
                saldo.saldoRestante(),
                saldo.statusAtualizado(),
                pixCopiaECola,
                qrCodeBase64,
                urlCheckoutGateway,
                integracaoReal
        );
    }

    private String calcularStatusPagamento(BigDecimal pago, BigDecimal total, String tipoIsencao) {
        String isencao = tipoIsencao != null ? tipoIsencao.trim().toUpperCase() : "NENHUMA";
        if (!"NENHUMA".equals(isencao) && total.compareTo(BigDecimal.ZERO) == 0 && pago.compareTo(BigDecimal.ZERO) == 0) {
            return "ISENTO";
        }
        if (pago.compareTo(total) >= 0) return "PAGO";
        if (pago.compareTo(BigDecimal.ZERO) > 0) return "PARCIAL";
        return "PENDENTE";
    }
}