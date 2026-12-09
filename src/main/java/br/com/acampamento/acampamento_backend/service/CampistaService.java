package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Campista;
import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import br.com.acampamento.acampamento_backend.domain.repository.CampistaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.EdicaoRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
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
public class CampistaService {

    private final CampistaRepository campistaRepository;
    private final EdicaoRepository edicaoRepository;
    private final EdicaoService edicaoService;
    private final TenantContext tenantContext;

    @Transactional(readOnly = true)
    public List<CampistaResponse> listarCampistasDaEdicao(UUID edicaoId) {
        Edicao edicao = edicaoService.buscarEdicaoDoTenant(edicaoId);
        return campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CampistaResponse> listarCampistasDaParoquia() {
        return campistaRepository.findByParoquiaIdOrderByCriadoEmDesc(tenantContext.getParoquiaId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CampistaResponse inscreverCampistaPublico(UUID edicaoId, CampistaRequest req) {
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

        if (!Boolean.TRUE.equals(req.autorizacaoAceita())) {
            throw new IllegalArgumentException("A autorização do responsável legal e o aceite LGPD são obrigatórios.");
        }

        String cpfLimpo = CpfUtils.limparDigitos(req.cpf());
        if (!cpfLimpo.isEmpty() && cpfLimpo.length() != 11) {
            throw new IllegalArgumentException("CPF do campista inválido (informe 11 dígitos ou deixe em branco).");
        }

        int proximoNumero = campistaRepository.countByEdicaoId(edicao.getId()) + 1;

        Campista novo = Campista.builder()
                .paroquia(edicao.getParoquia())
                .edicao(edicao)
                .numeroInscricao(proximoNumero)
                .nomeCompleto(req.nomeCompleto().trim())
                .cpf(cpfLimpo.isEmpty() ? null : cpfLimpo)
                .dataNascimento(req.dataNascimento())
                .sexo(req.sexo().trim().toUpperCase())
                .celularCampista(req.celularCampista())
                .redeSocial(req.redeSocial())
                .nomePai(req.nomePai())
                .nomeMae(req.nomeMae())
                .responsavelNome(req.responsavelNome().trim())
                .responsavelRg(req.responsavelRg().trim())
                .telefoneResponsavel(req.telefoneResponsavel().trim())
                .escola(req.escola())
                .sacramentos(req.sacramentos() != null ? new ArrayList<>(req.sacramentos()) : new ArrayList<>())
                .fezMirim(Boolean.TRUE.equals(req.fezMirim()))
                .tamanhoCamiseta(req.tamanhoCamiseta() != null ? req.tamanhoCamiseta() : "M")
                .familiarTrabalhando(req.familiarTrabalhando())
                .possuiAlertaMedico(Boolean.TRUE.equals(req.possuiAlertaMedico()))
                .descricaoMedica(req.descricaoMedica())
                .medicamentosContinuos(req.medicamentosContinuos() != null
                        ? new ArrayList<>(req.medicamentosContinuos())
                        : new ArrayList<>())
                .usoImagemAceito(Boolean.TRUE.equals(req.usoImagemAceito()))
                .autorizacaoLgpdAceita(true)
                .dataAceiteTermos(Instant.now())
                .valorPago(BigDecimal.ZERO)
                .build();

        return toResponse(campistaRepository.save(novo));
    }

    @Transactional
    public CampistaResponse atualizarPagamentoCampista(UUID campistaId, BigDecimal valorPago) {
        Campista cmp = campistaRepository.findById(campistaId)
                .orElseThrow(() -> new IllegalArgumentException("Campista não encontrado."));

        Edicao edicao = cmp.getEdicao();
        if (!edicao.getParoquia().getId().equals(tenantContext.getParoquiaId())
                || !edicao.getModalidadeCodigo().equalsIgnoreCase(tenantContext.getModalidadeCodigo())) {
            throw new IllegalStateException("Acesso negado a este campista.");
        }

        if (edicao.getStatus() == StatusEdicao.ENCERRADO) {
            throw new IllegalStateException("Edição encerrada não permite alterar pagamentos.");
        }

        if (valorPago.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O valor pago não pode ser negativo.");
        }

        cmp.setValorPago(valorPago);
        return toResponse(campistaRepository.save(cmp));
    }

    public CampistaResponse toResponse(Campista c) {
        Edicao ed = c.getEdicao();
        BigDecimal pago = c.getValorPago() != null ? c.getValorPago() : BigDecimal.ZERO;
        BigDecimal taxa = ed.getTaxaCampista() != null ? ed.getTaxaCampista() : BigDecimal.ZERO;

        String statusPagamento = pago.compareTo(taxa) >= 0
                ? "PAGO"
                : pago.compareTo(BigDecimal.ZERO) > 0 ? "PARCIAL" : "PENDENTE";

        return new CampistaResponse(
                c.getId(),
                c.getParoquia().getId(),
                ed.getId(),
                ed.getNome(),
                ed.getModalidadeCodigo(),
                c.getNumeroInscricao(),
                c.getNomeCompleto(),
                c.getCpf() != null ? CpfUtils.formatarCpf(c.getCpf()) : null,
                c.getDataNascimento(),
                c.getSexo(),
                c.getCelularCampista(),
                c.getNomePai(),
                c.getNomeMae(),
                c.getResponsavelNome(),
                c.getResponsavelRg(),
                c.getTelefoneResponsavel(),
                c.getEscola(),
                c.getSacramentos(),
                c.getFezMirim(),
                c.getTamanhoCamiseta(),
                c.getFamiliarTrabalhando(),
                c.getPossuiAlertaMedico(),
                c.getDescricaoMedica(),
                c.getMedicamentosContinuos(),
                c.getUsoImagemAceito(),
                c.getAutorizacaoLgpdAceita(),
                pago,
                statusPagamento
        );
    }
}