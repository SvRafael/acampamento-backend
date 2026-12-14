package br.com.acampamento.acampamento_backend.web.dto;

import br.com.acampamento.acampamento_backend.domain.entity.Pessoa.MedicamentoItem;
import br.com.acampamento.acampamento_backend.domain.enums.FuncaoEquipe;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AcampamentoDtos {

    // ==================== EDIÇÕES ====================

    public record EdicaoRequest(
            @NotBlank String nome,
            String localEvento,
            LocalDate dataInicio,
            LocalDate dataFim,
            @NotNull BigDecimal taxaCampista,
            @NotNull BigDecimal taxaEquipe,
            BigDecimal valorCamisetaTema,
            BigDecimal valorCamisetaServir,
            Integer limiteFaltas,
            StatusEdicao status,
            Boolean inscricoesPausadas,
            List<String> datasFormacoes
    ) {
        public EdicaoRequest(
                String nome,
                String localEvento,
                LocalDate dataInicio,
                LocalDate dataFim,
                BigDecimal taxaCampista,
                BigDecimal taxaEquipe,
                BigDecimal valorCamisetaTema,
                BigDecimal valorCamisetaServir,
                Integer limiteFaltas,
                StatusEdicao status,
                List<String> datasFormacoes
        ) {
            this(
                    nome, localEvento, dataInicio, dataFim, taxaCampista, taxaEquipe,
                    valorCamisetaTema, valorCamisetaServir, limiteFaltas, status,
                    null, datasFormacoes
            );
        }
    }

    public record EdicaoResponse(
            UUID id,
            UUID paroquiaId,
            String modalidade,
            String nome,
            String localEvento,
            LocalDate dataInicio,
            LocalDate dataFim,
            BigDecimal taxaCampista,
            BigDecimal taxaEquipe,
            BigDecimal valorCamisetaTema,
            BigDecimal valorCamisetaServir,
            Integer limiteFaltas,
            StatusEdicao status,
            Boolean inscricoesPausadas,
            List<String> datasFormacoes,
            Instant encerradoEm
    ) {}

    public record FinalizarEdicaoRequest(
            boolean promoverCampistasParaServos
    ) {}

    public record FinalizarEdicaoResponse(
            EdicaoResponse edicao,
            int campistasPromovidos,
            int campistasSemCpfIgnorados
    ) {}

    // ==================== CONFIGURAÇÕES (EQUIPES & MODALIDADES) ====================

    public record EquipeConfigRequest(
            String codigo,
            @NotBlank String nome,
            String icone
    ) {}

    public record EquipeConfigResponse(
            UUID id,
            String codigo,
            String nome,
            String icone,
            Integer ordem
    ) {}

    public record ModalidadeRequest(
            String codigo,
            @NotBlank String label,
            String requisitoCodigo,
            String descricao
    ) {}

    // ==================== PASSAPORTE ÚNICO & HISTÓRICO ====================

    public record PessoaRequest(
            UUID id,
            @NotBlank String cpf,
            @NotBlank String nomeCompleto,
            @NotBlank String sexo,
            LocalDate dataNascimento,
            String whatsapp,
            String tamanhoCamiseta,
            String instagram,
            String profissao,
            String tipoSanguineo,
            String alergias,
            List<MedicamentoItem> medicamentos,
            List<String> sacramentos,
            List<String> cursosSantoAndre,
            List<String> modalidadesConcluidas,
            List<String> historicoEquipes,
            String talentos,
            Boolean usoImagemAceito,
            Boolean lgpdAceito
    ) {
        public PessoaRequest(
                UUID id,
                String cpf,
                String nomeCompleto,
                String sexo,
                LocalDate dataNascimento,
                String whatsapp,
                String tamanhoCamiseta,
                String instagram,
                String profissao,
                String tipoSanguineo,
                String alergias,
                List<String> sacramentos,
                List<String> cursosSantoAndre,
                List<String> modalidadesConcluidas,
                List<String> historicoEquipes,
                String talentos,
                Boolean usoImagemAceito,
                Boolean lgpdAceito
        ) {
            this(
                    id, cpf, nomeCompleto, sexo, dataNascimento, whatsapp,
                    tamanhoCamiseta, instagram, profissao, tipoSanguineo, alergias,
                    null, sacramentos, cursosSantoAndre, modalidadesConcluidas,
                    historicoEquipes, talentos, usoImagemAceito, lgpdAceito
            );
        }
    }

    public record HistoricoCampistaItemDto(
            UUID id,
            UUID edicaoId,
            String edicaoNome,
            String modalidade,
            UUID paroquiaId,
            String paroquiaNome,
            boolean outraParoquia,
            LocalDate dataInicio,
            StatusEdicao statusEdicao,
            Integer numeroInscricao
    ) {}

    public record HistoricoServoItemDto(
            UUID id,
            UUID edicaoId,
            String edicaoNome,
            String modalidade,
            UUID paroquiaId,
            String paroquiaNome,
            boolean outraParoquia,
            LocalDate dataInicio,
            StatusEdicao statusEdicao,
            String equipeCodigo,
            String equipeNome,
            FuncaoEquipe funcao,
            long faltas
    ) {}

    public record HistoricoCompletoDto(
            List<HistoricoCampistaItemDto> comoCampista,
            List<HistoricoServoItemDto> comoServo,
            List<String> legadoEquipes,
            int totalComoCampista,
            int totalComoServo,
            long totalCoordenacoes
    ) {}

    public record PessoaResponse(
            UUID id,
            String cpf,
            String nomeCompleto,
            String sexo,
            LocalDate dataNascimento,
            String whatsapp,
            String tamanhoCamiseta,
            String instagram,
            String profissao,
            String tipoSanguineo,
            String alergias,
            List<MedicamentoItem> medicamentos,
            List<String> sacramentos,
            List<String> cursosSantoAndre,
            List<String> modalidadesConcluidas,
            List<String> historicoEquipes,
            String talentos,
            Boolean usoImagemAceito,
            Boolean lgpdAceito,
            HistoricoCompletoDto historicoCompleto
    ) {}

    // ==================== EQUIPE DE TRABALHO & FORMAÇÕES ====================

    public record AlocarServoRequest(
            @NotNull UUID pessoaId,
            String equipeAlocada,
            FuncaoEquipe funcao,
            Boolean servindoOutroAcampamento,
            String qualOutroAcampamento,
            List<String> indisponibilidadeDatas,
            String tamanhoCamisetaTema,
            String tamanhoCamisetaServir
    ) {}

    public record AtualizarAlocacaoRequest(
            String equipeAlocada,
            boolean limparEquipe,
            FuncaoEquipe funcao,
            Boolean servindoOutroAcampamento,
            String qualOutroAcampamento,
            List<String> indisponibilidadeDatas,
            String tamanhoCamisetaTema,
            String tamanhoCamisetaServir,
            String tipoIsencao,
            BigDecimal valorPago
    ) {
        public AtualizarAlocacaoRequest(
                String equipeAlocada,
                boolean limparEquipe,
                FuncaoEquipe funcao,
                Boolean servindoOutroAcampamento,
                String qualOutroAcampamento,
                List<String> indisponibilidadeDatas,
                String tamanhoCamisetaTema,
                String tamanhoCamisetaServir,
                BigDecimal valorPago
        ) {
            this(
                    equipeAlocada, limparEquipe, funcao, servindoOutroAcampamento,
                    qualOutroAcampamento, indisponibilidadeDatas, tamanhoCamisetaTema,
                    tamanhoCamisetaServir, null, valorPago
            );
        }
    }

    public record RegistrarPresencaRequest(
            @NotBlank String nomeFormacao,
            String status // P | F | J | PENDENTE (vazio limpa a marcação)
    ) {}

    public record ElegibilidadeDto(
            boolean apto,
            String motivo
    ) {}

    public record InscricaoEquipeResponse(
            UUID id,
            UUID edicaoId,
            UUID pessoaId,
            PessoaResponse pessoa,
            String equipeAlocada,
            FuncaoEquipe funcao,
            Boolean servindoOutroAcampamento,
            String qualOutroAcampamento,
            List<String> indisponibilidadeDatas,
            Map<String, String> presencas,
            String tamanhoCamisetaTema,
            String tamanhoCamisetaServir,
            String tipoIsencao,
            BigDecimal valorTotalDevido,
            BigDecimal valorPago,
            BigDecimal valorRestante,
            ElegibilidadeDto elegibilidade,
            boolean temFilhoCampista,
            long faltasNaoJustificadas,
            boolean estouroFaltas,
            String statusPagamento
    ) {
        public InscricaoEquipeResponse(
                UUID id,
                UUID edicaoId,
                UUID pessoaId,
                PessoaResponse pessoa,
                String equipeAlocada,
                FuncaoEquipe funcao,
                Boolean servindoOutroAcampamento,
                String qualOutroAcampamento,
                List<String> indisponibilidadeDatas,
                Map<String, String> presencas,
                String tamanhoCamisetaTema,
                String tamanhoCamisetaServir,
                BigDecimal valorTotalDevido,
                BigDecimal valorPago,
                BigDecimal valorRestante,
                ElegibilidadeDto elegibilidade,
                boolean temFilhoCampista,
                long faltasNaoJustificadas,
                boolean estouroFaltas,
                String statusPagamento
        ) {
            this(
                    id, edicaoId, pessoaId, pessoa, equipeAlocada, funcao,
                    servindoOutroAcampamento, qualOutroAcampamento, indisponibilidadeDatas,
                    presencas, tamanhoCamisetaTema, tamanhoCamisetaServir, "NENHUMA",
                    valorTotalDevido, valorPago, valorRestante, elegibilidade,
                    temFilhoCampista, faltasNaoJustificadas, estouroFaltas, statusPagamento
            );
        }
    }
}