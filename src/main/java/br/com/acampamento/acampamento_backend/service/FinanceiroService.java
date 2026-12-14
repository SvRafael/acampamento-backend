package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Campista;
import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import br.com.acampamento.acampamento_backend.domain.entity.InscricaoEquipe;
import br.com.acampamento.acampamento_backend.domain.entity.MovimentacaoFinanceira;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.enums.TipoMovimentacao;
import br.com.acampamento.acampamento_backend.domain.repository.CampistaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.InscricaoEquipeRepository;
import br.com.acampamento.acampamento_backend.domain.repository.MovimentacaoFinanceiraRepository;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceiroService {

    private final MovimentacaoFinanceiraRepository movimentacaoRepository;
    private final CampistaRepository campistaRepository;
    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final EdicaoService edicaoService;

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarMovimentacoes(UUID edicaoId) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);
        return movimentacaoRepository.findByEdicaoIdOrderByDataMovimentacaoDesc(edicao.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MovimentacaoResponse adicionarMovimentacao(UUID edicaoId, MovimentacaoRequest req) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);
        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Edição encerrada não permite novos lançamentos no caixa.");
        }

        MovimentacaoFinanceira nova = MovimentacaoFinanceira.builder()
                .edicao(edicao)
                .dataMovimentacao(req.data())
                .tipo(req.tipo())
                .categoria(req.categoria().trim())
                .descricao(req.descricao().trim())
                .formaPagamento(req.formaPagamento().trim())
                .valor(req.valor())
                .build();

        return toResponse(movimentacaoRepository.save(nova));
    }

    @Transactional(readOnly = true)
    public ResumoFinanceiroResponse obterResumoFinanceiro(UUID edicaoId) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);

        List<Campista> campistas = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());
        List<InscricaoEquipe> equipe = inscricaoEquipeRepository.findByEdicaoId(edicao.getId());
        List<MovimentacaoFinanceira> movs = movimentacaoRepository.findByEdicaoIdOrderByDataMovimentacaoDesc(edicao.getId());

        BigDecimal taxaCampista = edicao.getTaxaCampista() != null ? edicao.getTaxaCampista() : BigDecimal.ZERO;

        BigDecimal arrecadadoCampistas = campistas.stream()
                .map(c -> c.getValorPago() != null ? c.getValorPago() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal arrecadadoEquipe = equipe.stream()
                .map(e -> e.getValorPago() != null ? e.getValorPago() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal entradasExtras = movs.stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA)
                .map(MovimentacaoFinanceira::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalSaidas = movs.stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.SAIDA)
                .map(MovimentacaoFinanceira::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalArrecadado = arrecadadoCampistas.add(arrecadadoEquipe).add(entradasExtras);
        BigDecimal saldoLiquido = totalArrecadado.subtract(totalSaidas);

        BigDecimal pendenteCampistas = campistas.stream()
                .map(c -> {
                    String isencao = c.getTipoIsencao() != null ? c.getTipoIsencao().trim().toUpperCase() : "NENHUMA";
                    boolean isentoTaxa = "TAXA".equals(isencao) || "AMBOS".equals(isencao);
                    BigDecimal taxaEfetiva = isentoTaxa ? BigDecimal.ZERO : taxaCampista;
                    BigDecimal pago = c.getValorPago() != null ? c.getValorPago() : BigDecimal.ZERO;
                    return taxaEfetiva.subtract(pago).max(BigDecimal.ZERO);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendenteEquipe = equipe.stream()
                .map(e -> {
                    BigDecimal devido = e.recalcularValorTotalDevido();
                    BigDecimal pago = e.getValorPago() != null ? e.getValorPago() : BigDecimal.ZERO;
                    return devido.subtract(pago).max(BigDecimal.ZERO);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ResumoFinanceiroResponse(
                arrecadadoCampistas,
                arrecadadoEquipe,
                entradasExtras,
                totalArrecadado,
                totalSaidas,
                saldoLiquido,
                pendenteCampistas,
                pendenteEquipe
        );
    }

    private MovimentacaoResponse toResponse(MovimentacaoFinanceira m) {
        return new MovimentacaoResponse(
                m.getId(),
                m.getEdicao().getId(),
                m.getDataMovimentacao(),
                m.getTipo(),
                m.getCategoria(),
                m.getDescricao(),
                m.getFormaPagamento(),
                m.getValor()
        );
    }
}