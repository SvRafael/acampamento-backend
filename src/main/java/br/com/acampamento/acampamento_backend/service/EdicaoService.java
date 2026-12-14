package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Campista;
import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import br.com.acampamento.acampamento_backend.domain.entity.InscricaoEquipe;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.repository.CampistaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.EdicaoRepository;
import br.com.acampamento.acampamento_backend.domain.repository.InscricaoEquipeRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.PessoaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.util.CpfUtils;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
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
public class EdicaoService {

    private final EdicaoRepository edicaoRepository;
    private final ParoquiaRepository paroquiaRepository;
    private final CampistaRepository campistaRepository;
    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final PessoaRepository pessoaRepository;
    private final TenantContext tenantContext;

    @Transactional(readOnly = true)
    public List<EdicaoResponse> listarEdicoesDaFrente() {
        return edicaoRepository.findByParoquiaIdAndModalidadeCodigoOrderByDataInicioDesc(
                        tenantContext.getParoquiaId(),
                        tenantContext.getModalidadeCodigo()
                ).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EdicaoResponse criarEdicao(EdicaoRequest req) {
        Paroquia paroquia = paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        if (!paroquia.isAcessoEscritaLiberado()) {
            throw new IllegalStateException(
                "O período de teste gratuito de 5 dias encerrou. Ative sua assinatura em Configurações > Plano & Assinatura SaaS para continuar."
            );
        }

        Edicao nova = Edicao.builder()
                .paroquia(paroquia)
                .modalidadeCodigo(tenantContext.getModalidadeCodigo())
                .nome(req.nome().trim())
                .localEvento(req.localEvento())
                .dataInicio(req.dataInicio())
                .dataFim(req.dataFim())
                .taxaCampista(req.taxaCampista())
                .taxaEquipe(req.taxaEquipe())
                .valorCamisetaTema(req.valorCamisetaTema() != null ? req.valorCamisetaTema() : BigDecimal.ZERO)
                .valorCamisetaServir(req.valorCamisetaServir() != null ? req.valorCamisetaServir() : BigDecimal.ZERO)
                .limiteFaltas(req.limiteFaltas() != null ? req.limiteFaltas() : 2)
                .status(req.status() != null ? req.status() : StatusEdicao.INSCRICOES_ABERTAS)
                .datasFormacoes(req.datasFormacoes() != null ? new ArrayList<>(req.datasFormacoes()) : new ArrayList<>())
                .build();

        return toResponse(edicaoRepository.save(nova));
    }

    @Transactional
    public EdicaoResponse atualizarEdicao(UUID edicaoId, EdicaoRequest req) {
        Edicao edicao = buscarEdicaoDoTenant(edicaoId);
        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Esta edição já foi encerrada e está em modo somente leitura.");
        }

        edicao.setNome(req.nome().trim());
        edicao.setLocalEvento(req.localEvento());
        edicao.setDataInicio(req.dataInicio());
        edicao.setDataFim(req.dataFim());
        edicao.setTaxaCampista(req.taxaCampista());
        edicao.setTaxaEquipe(req.taxaEquipe());
        edicao.setValorCamisetaTema(req.valorCamisetaTema() != null ? req.valorCamisetaTema() : BigDecimal.ZERO);
        edicao.setValorCamisetaServir(req.valorCamisetaServir() != null ? req.valorCamisetaServir() : BigDecimal.ZERO);
        if (req.limiteFaltas() != null) edicao.setLimiteFaltas(req.limiteFaltas());
        if (req.status() != null) edicao.setStatus(req.status());
        if (req.datasFormacoes() != null) {
            edicao.setDatasFormacoes(new ArrayList<>(req.datasFormacoes()));
        }
        
        Edicao salva = edicaoRepository.save(edicao);

        List<InscricaoEquipe> inscricoesEquipe = inscricaoEquipeRepository.findByEdicaoId(salva.getId());
        if (!inscricoesEquipe.isEmpty()) {
            for (InscricaoEquipe ie : inscricoesEquipe) {
                ie.setEdicao(salva);
                ie.recalcularValorTotalDevido();
            }
            inscricaoEquipeRepository.saveAll(inscricoesEquipe);
        }

        return toResponse(salva);
    }

    @Transactional
    public FinalizarEdicaoResponse finalizarEdicao(UUID edicaoId, FinalizarEdicaoRequest req) {
        Edicao edicao = buscarEdicaoDoTenant(edicaoId);
        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Esta edição já está encerrada.");
        }

        int promovidos = 0;
        int semCpf = 0;

        if (req != null && req.promoverCampistasParaServos()) {
            Paroquia paroquia = edicao.getParoquia();
            List<Campista> campistas = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());

            for (Campista cmp : campistas) {
                String cpfLimpo = CpfUtils.limparDigitos(cmp.getCpf());
                if (cpfLimpo.length() != 11) {
                    semCpf++;
                    continue;
                }

                Pessoa pessoa = pessoaRepository.findByCpf(cpfLimpo)
                        .orElseGet(() -> Pessoa.builder()
                                .cpf(cpfLimpo)
                                .nomeCompleto(cmp.getNomeCompleto())
                                .sexo(cmp.getSexo() != null ? cmp.getSexo() : "M")
                                .dataNascimento(cmp.getDataNascimento())
                                .whatsapp(cmp.getCelularCampista() != null && !cmp.getCelularCampista().isBlank()
                                        ? cmp.getCelularCampista()
                                        : cmp.getTelefoneResponsavel())
                                .tamanhoCamiseta(cmp.getTamanhoCamiseta())
                                .instagram(cmp.getRedeSocial())
                                .alergias(Boolean.TRUE.equals(cmp.getPossuiAlertaMedico())
                                        ? cmp.getDescricaoMedica()
                                        : "Nenhuma")
                                .sacramentos(cmp.getSacramentos() != null
                                        ? new ArrayList<>(cmp.getSacramentos())
                                        : new ArrayList<>())
                                .usoImagemAceito(Boolean.TRUE.equals(cmp.getUsoImagemAceito()))
                                .lgpdAceito(true)
                                .dataAceiteTermos(Instant.now())
                                .build());

                pessoa.adicionarModalidadeConcluida(edicao.getModalidadeCodigo());
                pessoa.getParoquiasVinculadas().add(paroquia);
                pessoaRepository.save(pessoa);
                promovidos++;
            }
        }

        edicao.setStatus(StatusEdicao.ENCERRADO);
        edicao.setEncerradoEm(Instant.now());
        Edicao salva = edicaoRepository.save(edicao);

        return new FinalizarEdicaoResponse(toResponse(salva), promovidos, semCpf);
    }

    public Edicao buscarEdicaoDoTenant(UUID edicaoId) {
        Edicao edicao = edicaoRepository.findByIdAndParoquiaId(edicaoId, tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalArgumentException("Edição não encontrada nesta paróquia."));

        if (!edicao.getModalidadeCodigo().equalsIgnoreCase(tenantContext.getModalidadeCodigo())) {
            throw new IllegalStateException("Esta edição pertence à frente " + edicao.getModalidadeCodigo() + ".");
        }
        return edicao;
    }

    @Transactional
    public EdicaoResponse alternarPausaInscricoes(UUID edicaoId, boolean pausadas) {
        Edicao edicao = buscarEdicaoDoTenant(edicaoId);
        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Esta edição já foi encerrada.");
        }
        edicao.setInscricoesPausadas(pausadas);
        return toResponse(edicaoRepository.save(edicao));
    }

    public EdicaoResponse toResponse(Edicao ed) {
        return new EdicaoResponse(
                ed.getId(),
                ed.getParoquia().getId(),
                ed.getModalidadeCodigo(),
                ed.getNome(),
                ed.getLocalEvento(),
                ed.getDataInicio(),
                ed.getDataFim(),
                ed.getTaxaCampista(),
                ed.getTaxaEquipe(),
                ed.getValorCamisetaTema() != null ? ed.getValorCamisetaTema() : BigDecimal.ZERO,
                ed.getValorCamisetaServir() != null ? ed.getValorCamisetaServir() : BigDecimal.ZERO,
                ed.getLimiteFaltas(),
                ed.getStatus(),
                Boolean.TRUE.equals(ed.getInscricoesPausadas()),
                ed.getDatasFormacoes(),
                ed.getEncerradoEm()
        );
    }
}