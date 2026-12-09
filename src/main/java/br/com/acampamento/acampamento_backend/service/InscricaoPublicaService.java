package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import br.com.acampamento.acampamento_backend.domain.enums.FuncaoEquipe;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.repository.EdicaoRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ModalidadeResumoDto;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InscricaoPublicaService {

    private final EdicaoRepository edicaoRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final PassaporteService passaporteService;
    private final EquipeTrabalhoService equipeTrabalhoService;

    @Transactional(readOnly = true)
    public EdicaoPublicaResponse obterDadosPublicosEdicao(UUID edicaoId) {
        Edicao edicao = edicaoRepository.findById(edicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada."));

        Paroquia par = edicao.getParoquia();
        List<ModalidadeResumoDto> modalidades = modalidadeRepository
                .findByParoquiaIdOrderByCriadoEmAsc(par.getId()).stream()
                .map(m -> new ModalidadeResumoDto(
                        m.getId(), m.getCodigo(), m.getLabel(), m.getRequisitoCodigo(), m.getDescricao()
                ))
                .toList();

        return new EdicaoPublicaResponse(
                edicao.getId(),
                edicao.getNome(),
                edicao.getModalidadeCodigo(),
                edicao.getLocalEvento(),
                edicao.getDataInicio(),
                edicao.getDataFim(),
                edicao.getTaxaCampista(),
                edicao.getTaxaEquipe(),
                edicao.getValorCamisetaTema() != null ? edicao.getValorCamisetaTema() : BigDecimal.ZERO,
                edicao.getValorCamisetaServir() != null ? edicao.getValorCamisetaServir() : BigDecimal.ZERO,
                edicao.getStatus(),
                edicao.getDatasFormacoes(),
                par.getId(),
                par.getNome(),
                par.getCidade(),
                par.getMaxParcelasCartao(),
                par.getRepassarTaxaCartao(),
                modalidades
        );
    }

    @Transactional
    public InscricaoEquipeResponse inscreverServoPublico(UUID edicaoId, InscricaoEquipePublicaRequest req) {
        Edicao edicao = edicaoRepository.findById(edicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada."));

        if (!edicao.getParoquia().isAcessoEscritaLiberado()) {
            throw new IllegalStateException(
                "O período de teste gratuito de 5 dias encerrou. Ative sua assinatura em Configurações > Plano & Assinatura SaaS para continuar."
            );
        }

        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("As inscrições para esta edição já foram encerradas.");
        }

        if (!Boolean.TRUE.equals(req.lgpdAceito())) {
            throw new IllegalArgumentException("O aceite dos Termos de Uso e Política de Privacidade (LGPD) é obrigatório.");
        }

        Pessoa pessoa = passaporteService.salvarOuAtualizarPassaporte(
                new PessoaRequest(
                        null,
                        req.cpf(),
                        req.nomeCompleto(),
                        req.sexo(),
                        req.dataNascimento(),
                        req.whatsapp(),
                        req.tamanhoCamiseta(),
                        req.instagram(),
                        req.profissao(),
                        req.tipoSanguineo(),
                        req.alergias(),
                        req.sacramentos(),
                        req.cursosSantoAndre(),
                        req.modalidadesConcluidas(),
                        null,
                        req.talentos(),
                        req.usoImagemAceito(),
                        true
                ),
                edicao.getParoquia().getId()
        );

        return equipeTrabalhoService.alocarServo(
                edicao.getId(),
                new AlocarServoRequest(
                        pessoa.getId(),
                        null,
                        FuncaoEquipe.SERVO,
                        req.servindoOutroAcampamento(),
                        req.qualOutroAcampamento(),
                        req.indisponibilidadeDatas(),
                        req.tamanhoCamisetaTema(),
                        req.tamanhoCamisetaServir()
                )
        );
    }
}