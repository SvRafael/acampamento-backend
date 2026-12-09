package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.*;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.enums.StatusTransacaoOnline;
import br.com.acampamento.acampamento_backend.domain.enums.TipoInscricaoPagamento;
import br.com.acampamento.acampamento_backend.domain.repository.*;
import br.com.acampamento.acampamento_backend.util.CpfUtils;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import lombok.RequiredArgsConstructor;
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

    @Transactional(readOnly = true)
    public List<ItemInscricaoPagamentoDto> consultarInscricoesPorCpf(UUID edicaoId, String cpf) {
        Edicao edicao = edicaoRepository.findById(edicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada."));

        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) {
            return List.of();
        }

        List<ItemInscricaoPagamentoDto> resultados = new ArrayList<>();

        // 1. Verifica inscrição como Equipe de Trabalho (Taxa + Camisetas selecionadas)
        pessoaRepository.findByCpf(cpfLimpo).ifPresent(pessoa ->
                inscricaoEquipeRepository.findByEdicaoIdAndPessoaId(edicao.getId(), pessoa.getId())
                        .ifPresent(ie -> {
                            BigDecimal total = ie.getValorTotalDevido() != null
                                    ? ie.getValorTotalDevido()
                                    : ie.recalcularValorTotalDevido();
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
                                    calcularStatusPagamento(pago, total)
                            ));
                        })
        );

        // 2. Verifica inscrição como Campista
        campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId()).stream()
                .filter(c -> cpfLimpo.equals(CpfUtils.limparDigitos(c.getCpf())))
                .forEach(cmp -> {
                    BigDecimal total = edicao.getTaxaCampista() != null ? edicao.getTaxaCampista() : BigDecimal.ZERO;
                    BigDecimal pago = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
                    BigDecimal restante = total.subtract(pago).max(BigDecimal.ZERO);

                    resultados.add(new ItemInscricaoPagamentoDto(
                            cmp.getId(),
                            TipoInscricaoPagamento.CAMPISTA,
                            "Campista (Inscrição #" + cmp.getNumeroInscricao() + ")",
                            "Participante / Campista",
                            CpfUtils.mascararNomeLgpd(cmp.getNomeCompleto()),
                            CpfUtils.formatarCpf(cmp.getCpf()),
                            total,
                            pago,
                            restante,
                            calcularStatusPagamento(pago, total)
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
        String gateway = paroquia.getGatewayPagamento() != null ? paroquia.getGatewayPagamento() : "ASAAS";
        String txId = "TX-" + UUID.randomUUID();
        String nsu = "NSU-" + String.valueOf(System.currentTimeMillis()).substring(5);

        PagamentoOnline transacao = PagamentoOnline.builder()
                .edicao(edicao)
                .tipoInscricao(req.tipoInscricao())
                .registroId(req.registroId())
                .gateway(gateway)
                .gatewayTxId(txId)
                .protocoloNsu(nsu)
                .formaPagamento(req.formaPagamento().toUpperCase())
                .parcelas(req.parcelas() != null && req.parcelas() > 0 ? req.parcelas() : 1)
                .valorLiquidoParoquia(req.valorLiquidoPago())
                .valorCobradoPagador(req.valorCobradoTotal() != null ? req.valorCobradoTotal() : req.valorLiquidoPago())
                .status(StatusTransacaoOnline.AGUARDANDO)
                .build();

        transacao = pagamentoOnlineRepository.save(transacao);

        if (req.simularConfirmacaoImediata()) {
            return efetivarBaixaTransacao(transacao);
        }

        SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(edicao, req.tipoInscricao(), req.registroId());
        return montarComprovante(transacao, saldoAtual);
    }

    @Transactional
    public ComprovantePagamentoResponse processarWebhook(WebhookPagamentoRequest req) {
        PagamentoOnline transacao = pagamentoOnlineRepository.findByGatewayTxId(req.gatewayTxId().trim())
                .orElseThrow(() -> new IllegalArgumentException("Transação não localizada para gatewayTxId: " + req.gatewayTxId()));

        if (transacao.getStatus() == StatusTransacaoOnline.CONFIRMADO) {
            SaldoAtualizadoDto saldoAtual = consultarSaldoRegistro(
                    transacao.getEdicao(), transacao.getTipoInscricao(), transacao.getRegistroId()
            );
            return montarComprovante(transacao, saldoAtual);
        }

        String statusUpper = req.status().trim().toUpperCase();
        if (List.of("CONFIRMED", "PAID", "RECEIVED", "CONFIRMADO").contains(statusUpper)) {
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
        return montarComprovante(transacao, saldoAtual);
    }

    private record SaldoAtualizadoDto(BigDecimal novoValorPago, BigDecimal saldoRestante, String statusAtualizado) {}

    private ComprovantePagamentoResponse efetivarBaixaTransacao(PagamentoOnline transacao) {
        Edicao edicao = transacao.getEdicao();
        BigDecimal valorAdd = transacao.getValorLiquidoParoquia();
        SaldoAtualizadoDto saldo;

        if (transacao.getTipoInscricao() == TipoInscricaoPagamento.EQUIPE) {
            InscricaoEquipe ie = inscricaoEquipeRepository.findById(transacao.getRegistroId())
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de equipe não encontrada."));

            BigDecimal totalTaxa = ie.getValorTotalDevido() != null
                    ? ie.getValorTotalDevido()
                    : ie.recalcularValorTotalDevido();
            BigDecimal atual = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
            BigDecimal novoPago = atual.add(valorAdd).min(totalTaxa);

            ie.setValorPago(novoPago);
            inscricaoEquipeRepository.save(ie);

            BigDecimal restante = totalTaxa.subtract(novoPago).max(BigDecimal.ZERO);
            saldo = new SaldoAtualizadoDto(novoPago, restante, calcularStatusPagamento(novoPago, totalTaxa));
        } else {
            Campista cmp = campistaRepository.findById(transacao.getRegistroId())
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de campista não encontrada."));

            BigDecimal totalTaxa = edicao.getTaxaCampista() != null ? edicao.getTaxaCampista() : BigDecimal.ZERO;
            BigDecimal atual = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
            BigDecimal novoPago = atual.add(valorAdd).min(totalTaxa);

            cmp.setValorPago(novoPago);
            campistaRepository.save(cmp);

            BigDecimal restante = totalTaxa.subtract(novoPago).max(BigDecimal.ZERO);
            saldo = new SaldoAtualizadoDto(novoPago, restante, calcularStatusPagamento(novoPago, totalTaxa));
        }

        transacao.setStatus(StatusTransacaoOnline.CONFIRMADO);
        transacao.setConfirmadoEm(Instant.now());
        pagamentoOnlineRepository.save(transacao);

        return montarComprovante(transacao, saldo);
    }

    private SaldoAtualizadoDto consultarSaldoRegistro(Edicao edicao, TipoInscricaoPagamento tipo, UUID registroId) {
        if (tipo == TipoInscricaoPagamento.EQUIPE) {
            InscricaoEquipe ie = inscricaoEquipeRepository.findById(registroId)
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de equipe não encontrada."));
            BigDecimal total = ie.getValorTotalDevido() != null
                    ? ie.getValorTotalDevido()
                    : ie.recalcularValorTotalDevido();
            BigDecimal pago = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
            return new SaldoAtualizadoDto(pago, total.subtract(pago).max(BigDecimal.ZERO), calcularStatusPagamento(pago, total));
        } else {
            Campista cmp = campistaRepository.findById(registroId)
                    .orElseThrow(() -> new IllegalArgumentException("Inscrição de campista não encontrada."));
            BigDecimal total = edicao.getTaxaCampista() != null ? edicao.getTaxaCampista() : BigDecimal.ZERO;
            BigDecimal pago = cmp.getValorPago() != null ? cmp.getValorPago() : BigDecimal.ZERO;
            return new SaldoAtualizadoDto(pago, total.subtract(pago).max(BigDecimal.ZERO), calcularStatusPagamento(pago, total));
        }
    }

    private ComprovantePagamentoResponse montarComprovante(PagamentoOnline t, SaldoAtualizadoDto saldo) {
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
                saldo.statusAtualizado()
        );
    }

    private String calcularStatusPagamento(BigDecimal pago, BigDecimal total) {
        if (pago.compareTo(total) >= 0) return "PAGO";
        if (pago.compareTo(BigDecimal.ZERO) > 0) return "PARCIAL";
        return "PENDENTE";
    }
}