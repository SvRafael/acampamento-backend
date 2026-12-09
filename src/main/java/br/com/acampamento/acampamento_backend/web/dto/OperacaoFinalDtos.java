package br.com.acampamento.acampamento_backend.web.dto;

import br.com.acampamento.acampamento_backend.domain.entity.Campista.MedicamentoContinuo;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.enums.StatusTransacaoOnline;
import br.com.acampamento.acampamento_backend.domain.enums.TipoInscricaoPagamento;
import br.com.acampamento.acampamento_backend.domain.enums.TipoMovimentacao;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ModalidadeResumoDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class OperacaoFinalDtos {

    // ==================== PORTAL PÚBLICO DA EDIÇÃO ====================

    public record EdicaoPublicaResponse(
            UUID id,
            String nome,
            String modalidade,
            String localEvento,
            LocalDate dataInicio,
            LocalDate dataFim,
            BigDecimal taxaCampista,
            BigDecimal taxaEquipe,
            BigDecimal valorCamisetaTema,
            BigDecimal valorCamisetaServir,
            StatusEdicao status,
            List<String> datasFormacoes,
            UUID paroquiaId,
            String paroquiaNome,
            String paroquiaCidade,
            Integer maxParcelasCartao,
            Boolean repassarTaxaCartao,
            List<ModalidadeResumoDto> modalidadesParoquia
    ) {}

    public record InscricaoEquipePublicaRequest(
            @NotBlank String cpf,
            @NotBlank String nomeCompleto,
            @NotBlank String sexo,
            LocalDate dataNascimento,
            @NotBlank String whatsapp,
            String tamanhoCamiseta,
            String tamanhoCamisetaTema,
            String tamanhoCamisetaServir,
            String instagram,
            String profissao,
            String tipoSanguineo,
            String alergias,
            List<String> sacramentos,
            List<String> cursosSantoAndre,
            List<String> modalidadesConcluidas,
            String talentos,
            Boolean servindoOutroAcampamento,
            String qualOutroAcampamento,
            List<String> indisponibilidadeDatas,
            Boolean usoImagemAceito,
            @NotNull Boolean lgpdAceito
    ) {}

    // ==================== CAMPISTAS ====================

    public record CampistaRequest(
            @NotBlank String nomeCompleto,
            String cpf,
            LocalDate dataNascimento,
            @NotBlank String sexo,
            String celularCampista,
            String redeSocial,
            String nomePai,
            String nomeMae,
            @NotBlank String responsavelNome,
            @NotBlank String responsavelRg,
            @NotBlank String telefoneResponsavel,
            String escola,
            List<String> sacramentos,
            Boolean fezMirim,
            String tamanhoCamiseta,
            String familiarTrabalhando,
            Boolean possuiAlertaMedico,
            String descricaoMedica,
            List<MedicamentoContinuo> medicamentosContinuos,
            Boolean usoImagemAceito,
            @NotNull Boolean autorizacaoAceita
    ) {}

    public record CampistaResponse(
            UUID id,
            UUID paroquiaId,
            UUID edicaoId,
            String nomeEdicaoOrigem,
            String modalidadeOrigem,
            Integer numeroInscricao,
            String nomeCompleto,
            String cpf,
            LocalDate dataNascimento,
            String sexo,
            String celularCampista,
            String nomePai,
            String nomeMae,
            String responsavelNome,
            String responsavelRg,
            String telefoneResponsavel,
            String escola,
            List<String> sacramentos,
            Boolean fezMirim,
            String tamanhoCamiseta,
            String familiarTrabalhando,
            Boolean possuiAlertaMedico,
            String descricaoMedica,
            List<MedicamentoContinuo> medicamentosContinuos,
            Boolean usoImagemAceito,
            Boolean autorizacaoAceita,
            BigDecimal valorPago,
            String statusPagamento
    ) {}

    public record AtualizarPagamentoCampistaRequest(
            @NotNull BigDecimal valorPago
    ) {}

    // ==================== FINANCEIRO / LIVRO CAIXA ====================

    public record MovimentacaoRequest(
            @NotNull LocalDate data,
            @NotNull TipoMovimentacao tipo,
            @NotBlank String categoria,
            @NotBlank String descricao,
            @NotBlank String formaPagamento,
            @NotNull @Positive BigDecimal valor
    ) {}

    public record MovimentacaoResponse(
            UUID id,
            UUID edicaoId,
            LocalDate data,
            TipoMovimentacao tipo,
            String categoria,
            String descricao,
            String formaPagamento,
            BigDecimal valor
    ) {}

    public record ResumoFinanceiroResponse(
            BigDecimal arrecadadoCampistas,
            BigDecimal arrecadadoEquipe,
            BigDecimal entradasExtras,
            BigDecimal totalArrecadado,
            BigDecimal totalSaidas,
            BigDecimal saldoLiquido,
            BigDecimal pendenteCampistas,
            BigDecimal pendenteEquipe
    ) {}

    // ==================== CHECKOUT PÚBLICO & WEBHOOKS ====================

    public record ItemInscricaoPagamentoDto(
            UUID registroId,
            TipoInscricaoPagamento tipoInscricao,
            String rotuloTipo,
            String detalheEquipe,
            String nomeMascarado,
            String cpf,
            BigDecimal valorTotal,
            BigDecimal valorPago,
            BigDecimal saldoRestante,
            String statusPagamento
    ) {}

    public record CriarPagamentoPublicoRequest(
            @NotNull TipoInscricaoPagamento tipoInscricao,
            @NotNull UUID registroId,
            @NotNull @Positive BigDecimal valorLiquidoPago,
            BigDecimal valorCobradoTotal,
            @NotBlank String formaPagamento, // PIX | CARTAO_CREDITO
            Integer parcelas,
            boolean simularConfirmacaoImediata
    ) {}

    public record ComprovantePagamentoResponse(
            UUID id,
            String gatewayTxId,
            String protocolo,
            UUID edicaoId,
            TipoInscricaoPagamento tipoInscricao,
            UUID registroId,
            StatusTransacaoOnline statusTransacao,
            Instant dataHora,
            BigDecimal valorLiquidoPago,
            BigDecimal valorCobradoTotal,
            String formaPagamento,
            Integer parcelas,
            BigDecimal novoValorPago,
            BigDecimal saldoRestante,
            String statusAtualizado
    ) {}

    public record WebhookPagamentoRequest(
            @NotBlank String gatewayTxId,
            @NotBlank String status, // CONFIRMED | PAID | RECEIVED | CANCELLED | REFUNDED
            String gateway
    ) {}
}