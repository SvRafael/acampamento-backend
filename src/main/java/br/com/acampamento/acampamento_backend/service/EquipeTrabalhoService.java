package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.*;
import br.com.acampamento.acampamento_backend.domain.enums.FuncaoEquipe;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.repository.*;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EquipeTrabalhoService {

    private static final Set<String> TIPOS_ISENCAO_VALIDOS = Set.of("NENHUMA", "TAXA", "CAMISETA", "AMBOS");

    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final PessoaRepository pessoaRepository;
    private final CampistaRepository campistaRepository;
    private final EdicaoService edicaoService;
    private final PassaporteService passaporteService;
    private final ElegibilidadeService elegibilidadeService;
    private final TenantContext tenantContext;

    @Transactional(readOnly = true)
    public List<InscricaoEquipeResponse> listarEquipeDaEdicao(UUID edicaoId) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);
        List<Campista> campistasEdicao = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());

        return inscricaoEquipeRepository.findByEdicaoId(edicao.getId()).stream()
                .map(ie -> toResponse(ie, edicao, campistasEdicao))
                .toList();
    }

    @Transactional
    public InscricaoEquipeResponse alocarServo(UUID edicaoId, AlocarServoRequest req) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);
        return alocarServoNaEdicao(edicao, req);
    }

    @Transactional
    public InscricaoEquipeResponse alocarServoNaEdicao(Edicao edicao, AlocarServoRequest req) {
        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Não é possível alterar equipe de uma edição encerrada.");
        }

        if (!edicao.getParoquia().isAcessoEscritaLiberado()) {
            throw new IllegalStateException(
                "O período de teste gratuito de 5 dias encerrou. Ative sua assinatura em Configurações > Plano & Assinatura SaaS para continuar."
            );
        }

        Pessoa pessoa = pessoaRepository.findById(req.pessoaId())
                .orElseThrow(() -> new IllegalArgumentException("Servo não encontrado no Passaporte Único."));

        pessoa.getParoquiasVinculadas().add(edicao.getParoquia());
        pessoaRepository.save(pessoa);

        InscricaoEquipe inscricao = inscricaoEquipeRepository
                .findByEdicaoIdAndPessoaId(edicao.getId(), pessoa.getId())
                .orElseGet(() -> InscricaoEquipe.builder()
                        .edicao(edicao)
                        .pessoa(pessoa)
                        .valorPago(BigDecimal.ZERO)
                        .tamanhoCamisetaTema("NAO_COMPRAR")
                        .tamanhoCamisetaServir("NAO_COMPRAR")
                        .tipoIsencao("NENHUMA")
                        .build());

        if (req.equipeAlocada() != null) {
            inscricao.setEquipeAlocada(req.equipeAlocada().isBlank() ? null : req.equipeAlocada());
        }

        if (req.funcao() != null) {
            inscricao.setFuncao(req.funcao());
        } else if (inscricao.getFuncao() == null) {
            inscricao.setFuncao(FuncaoEquipe.SERVO);
        }

        inscricao.setServindoOutroAcampamento(Boolean.TRUE.equals(req.servindoOutroAcampamento()));
        inscricao.setQualOutroAcampamento(req.qualOutroAcampamento());
        if (req.indisponibilidadeDatas() != null) {
            inscricao.setIndisponibilidadeDatas(new ArrayList<>(req.indisponibilidadeDatas()));
        }

        if (req.tamanhoCamisetaTema() != null) {
            inscricao.setTamanhoCamisetaTema(normalizarCamiseta(req.tamanhoCamisetaTema()));
        } else if (inscricao.getTamanhoCamisetaTema() == null) {
            inscricao.setTamanhoCamisetaTema("NAO_COMPRAR");
        }

        if (req.tamanhoCamisetaServir() != null) {
            inscricao.setTamanhoCamisetaServir(normalizarCamiseta(req.tamanhoCamisetaServir()));
        } else if (inscricao.getTamanhoCamisetaServir() == null) {
            inscricao.setTamanhoCamisetaServir("NAO_COMPRAR");
        }

        inscricao.recalcularValorTotalDevido();

        InscricaoEquipe salva = inscricaoEquipeRepository.save(inscricao);
        List<Campista> campistasEdicao = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());
        return toResponse(salva, edicao, campistasEdicao);
    }

    @Transactional
    public InscricaoEquipeResponse atualizarAlocacao(UUID inscricaoId, AtualizarAlocacaoRequest req) {
        InscricaoEquipe inscricao = buscarInscricaoDoTenant(inscricaoId);
        Edicao edicao = inscricao.getEdicao();

        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Não é possível alterar equipe de uma edição encerrada.");
        }

        if (req.limparEquipe()) {
            inscricao.setEquipeAlocada(null);
        } else if (req.equipeAlocada() != null) {
            inscricao.setEquipeAlocada(req.equipeAlocada().isBlank() ? null : req.equipeAlocada());
        }

        if (req.funcao() != null) inscricao.setFuncao(req.funcao());
        if (req.servindoOutroAcampamento() != null) {
            inscricao.setServindoOutroAcampamento(req.servindoOutroAcampamento());
        }
        if (req.qualOutroAcampamento() != null) {
            inscricao.setQualOutroAcampamento(req.qualOutroAcampamento());
        }
        if (req.indisponibilidadeDatas() != null) {
            inscricao.setIndisponibilidadeDatas(new ArrayList<>(req.indisponibilidadeDatas()));
        }
        if (req.tamanhoCamisetaTema() != null) {
            inscricao.setTamanhoCamisetaTema(normalizarCamiseta(req.tamanhoCamisetaTema()));
        }
        if (req.tamanhoCamisetaServir() != null) {
            inscricao.setTamanhoCamisetaServir(normalizarCamiseta(req.tamanhoCamisetaServir()));
        }
        if (req.tipoIsencao() != null && !req.tipoIsencao().isBlank()) {
            String normalizado = req.tipoIsencao().trim().toUpperCase();
            if (!TIPOS_ISENCAO_VALIDOS.contains(normalizado)) {
                throw new IllegalArgumentException("Tipo de isenção inválido.");
            }
            String atual = inscricao.getTipoIsencao() != null
                    ? inscricao.getTipoIsencao().trim().toUpperCase()
                    : "NENHUMA";
            if (!atual.equals(normalizado) && !tenantContext.isDirecaoGeral()) {
                throw new AccessDeniedException("Apenas a Direção Geral pode conceder ou alterar isenções.");
            }
            inscricao.setTipoIsencao(normalizado);
        }

        inscricao.recalcularValorTotalDevido();

        if (req.valorPago() != null) {
            if (req.valorPago().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("O valor pago não pode ser negativo.");
            }
            inscricao.setValorPago(req.valorPago());
        }

        InscricaoEquipe salva = inscricaoEquipeRepository.save(inscricao);
        List<Campista> campistasEdicao = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());
        return toResponse(salva, edicao, campistasEdicao);
    }

    @Transactional
    public void cortarServoDaEdicao(UUID inscricaoId) {
        InscricaoEquipe inscricao = buscarInscricaoDoTenant(inscricaoId);
        if (inscricao.getEdicao().getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Edição encerrada não permite exclusões.");
        }
        inscricaoEquipeRepository.delete(inscricao);
    }

    @Transactional
    public InscricaoEquipeResponse registrarPresenca(UUID inscricaoId, RegistrarPresencaRequest req) {
        InscricaoEquipe inscricao = buscarInscricaoDoTenant(inscricaoId);
        Edicao edicao = inscricao.getEdicao();

        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Edição encerrada não permite alterar chamadas.");
        }

        Map<String, String> presencas = new HashMap<>(
                inscricao.getPresencas() != null ? inscricao.getPresencas() : Map.of()
        );

        String statusLimpo = req.status() != null ? req.status().trim().toUpperCase() : "";
        if (statusLimpo.isEmpty() || "PENDENTE".equals(statusLimpo) || "LIMPAR".equals(statusLimpo)) {
            presencas.remove(req.nomeFormacao());
        } else {
            presencas.put(req.nomeFormacao(), statusLimpo);
        }

        inscricao.setPresencas(presencas);

        InscricaoEquipe salva = inscricaoEquipeRepository.save(inscricao);
        List<Campista> campistasEdicao = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId());
        return toResponse(salva, edicao, campistasEdicao);
    }

    private String normalizarCamiseta(String tamanho) {
        if (tamanho == null || tamanho.isBlank()) {
            return "NAO_COMPRAR";
        }
        return tamanho.trim().toUpperCase();
    }

    private InscricaoEquipe buscarInscricaoDoTenant(UUID inscricaoId) {
        InscricaoEquipe inscricao = inscricaoEquipeRepository.findById(inscricaoId)
                .orElseThrow(() -> new IllegalArgumentException("Inscrição de equipe não encontrada."));

        Edicao edicao = inscricao.getEdicao();
        if (!edicao.getParoquia().getId().equals(tenantContext.getParoquiaId())
                || !edicao.getModalidadeCodigo().equalsIgnoreCase(tenantContext.getModalidadeCodigo())) {
            throw new IllegalStateException("Acesso negado a esta inscrição.");
        }
        return inscricao;
    }

    private InscricaoEquipeResponse toResponse(
            InscricaoEquipe ie,
            Edicao edicao,
            List<Campista> campistasEdicao
    ) {
        Pessoa pessoa = ie.getPessoa();
        PessoaResponse pessoaDto = passaporteService.toResponse(pessoa, edicao.getParoquia().getId());

        ElegibilidadeDto elegibilidade = elegibilidadeService.validar(
                edicao.getParoquia().getId(),
                pessoa.getModalidadesConcluidas(),
                edicao.getModalidadeCodigo()
        );

        String nomeServoLower = pessoa.getNomeCompleto().toLowerCase();
        boolean temFilhoCampista = campistasEdicao.stream().anyMatch(c ->
                (c.getNomePai() != null && c.getNomePai().toLowerCase().contains(nomeServoLower)) ||
                (c.getNomeMae() != null && c.getNomeMae().toLowerCase().contains(nomeServoLower)) ||
                (c.getFamiliarTrabalhando() != null && c.getFamiliarTrabalhando().toLowerCase().contains(nomeServoLower))
        );

        long faltasNaoJustificadas = ie.getPresencas() == null ? 0L
                : ie.getPresencas().values().stream().filter("F"::equalsIgnoreCase).count();

        int limiteFaltas = edicao.getLimiteFaltas() != null ? edicao.getLimiteFaltas() : 2;
        boolean estouroFaltas = faltasNaoJustificadas >= limiteFaltas;

        String tipoIsencao = (ie.getTipoIsencao() != null && !ie.getTipoIsencao().isBlank())
                ? ie.getTipoIsencao().trim().toUpperCase()
                : "NENHUMA";

        BigDecimal devido = ie.recalcularValorTotalDevido();
        BigDecimal pago = ie.getValorPago() != null ? ie.getValorPago() : BigDecimal.ZERO;
        BigDecimal restante = devido.subtract(pago).max(BigDecimal.ZERO);

        String statusPagamento;
        if (!"NENHUMA".equals(tipoIsencao) && devido.compareTo(BigDecimal.ZERO) == 0 && pago.compareTo(BigDecimal.ZERO) == 0) {
            statusPagamento = "ISENTO";
        } else if (pago.compareTo(devido) >= 0) {
            statusPagamento = "PAGO";
        } else if (pago.compareTo(BigDecimal.ZERO) > 0) {
            statusPagamento = "PARCIAL";
        } else {
            statusPagamento = "PENDENTE";
        }

        return new InscricaoEquipeResponse(
                ie.getId(),
                edicao.getId(),
                pessoa.getId(),
                pessoaDto,
                ie.getEquipeAlocada(),
                ie.getFuncao(),
                ie.getServindoOutroAcampamento(),
                ie.getQualOutroAcampamento(),
                ie.getIndisponibilidadeDatas(),
                ie.getPresencas(),
                ie.getTamanhoCamisetaTema() != null ? ie.getTamanhoCamisetaTema() : "NAO_COMPRAR",
                ie.getTamanhoCamisetaServir() != null ? ie.getTamanhoCamisetaServir() : "NAO_COMPRAR",
                tipoIsencao,
                devido,
                pago,
                restante,
                elegibilidade,
                temFilhoCampista,
                faltasNaoJustificadas,
                estouroFaltas,
                statusPagamento
        );
    }
}