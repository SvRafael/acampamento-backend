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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CampistaService {

    private static final Set<String> TIPOS_ISENCAO_VALIDOS = Set.of("NENHUMA", "TAXA", "CAMISETA", "AMBOS");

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

        if (Boolean.TRUE.equals(edicao.getInscricoesPausadas())) {
            throw new IllegalStateException("As inscrições online para esta edição estão temporariamente pausadas pela coordenação.");
        }

        if (!Boolean.TRUE.equals(req.autorizacaoAceita())) {
            throw new IllegalArgumentException("A autorização do responsável legal e o aceite LGPD são obrigatórios.");
        }

        String cpfLimpo = CpfUtils.limparDigitos(req.cpf());
        if (!cpfLimpo.isEmpty() && cpfLimpo.length() != 11) {
            throw new IllegalArgumentException("CPF do campista inválido (informe 11 dígitos ou deixe em branco).");
        }

        if (!cpfLimpo.isEmpty() && campistaRepository.findByEdicaoIdAndCpf(edicao.getId(), cpfLimpo).isPresent()) {
            throw new IllegalStateException("Já existe uma inscrição de campista com este CPF nesta edição.");
        }

        String nomeNormalizado = req.nomeCompleto().trim().toLowerCase().replaceAll("\\s+", " ");
        String telRespLimpo = CpfUtils.limparDigitos(req.telefoneResponsavel());
        boolean duplicadoPorDados = campistaRepository.findByEdicaoIdOrderByNumeroInscricaoAsc(edicao.getId())
                .stream()
                .anyMatch(c -> c.getNomeCompleto() != null
                        && c.getNomeCompleto().trim().toLowerCase().replaceAll("\\s+", " ").equals(nomeNormalizado)
                        && Objects.equals(c.getDataNascimento(), req.dataNascimento())
                        && CpfUtils.limparDigitos(c.getTelefoneResponsavel()).equals(telRespLimpo));

        if (duplicadoPorDados) {
            throw new IllegalStateException("Este(a) campista já possui inscrição registrada nesta edição.");
        }

        int proximoNumero = campistaRepository.countByEdicaoId(edicao.getId()) + 1;

        List<Campista.MedicamentoContinuo> medicamentos = req.medicamentosContinuos() != null
                ? new ArrayList<>(req.medicamentosContinuos())
                : new ArrayList<>();

        boolean temDescricaoMedica = req.descricaoMedica() != null && !req.descricaoMedica().isBlank();
        boolean alertaMedico = Boolean.TRUE.equals(req.possuiAlertaMedico())
                || temDescricaoMedica
                || !medicamentos.isEmpty();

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
                .possuiAlertaMedico(alertaMedico)
                .descricaoMedica(req.descricaoMedica())
                .medicamentosContinuos(medicamentos)
                .usoImagemAceito(Boolean.TRUE.equals(req.usoImagemAceito()))
                .autorizacaoLgpdAceita(true)
                .dataAceiteTermos(Instant.now())
                .tipoIsencao("NENHUMA")
                .valorPago(BigDecimal.ZERO)
                .build();

        return toResponse(campistaRepository.save(novo));
    }

    @Transactional
    public CampistaResponse atualizarPagamentoCampista(UUID campistaId, BigDecimal valorPago) {
        return atualizarPagamentoCampista(campistaId, valorPago, null);
    }

    @Transactional
    public CampistaResponse atualizarPagamentoCampista(UUID campistaId, BigDecimal valorPago, String tipoIsencao) {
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

        if (valorPago == null || valorPago.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O valor pago não pode ser negativo.");
        }

        if (tipoIsencao != null && !tipoIsencao.isBlank()) {
            String normalizado = tipoIsencao.trim().toUpperCase();
            if (!TIPOS_ISENCAO_VALIDOS.contains(normalizado)) {
                throw new IllegalArgumentException("Tipo de isenção inválido.");
            }
            String atual = cmp.getTipoIsencao() != null ? cmp.getTipoIsencao().trim().toUpperCase() : "NENHUMA";
            if (!atual.equals(normalizado) && !tenantContext.isDirecaoGeral()) {
                throw new AccessDeniedException("Apenas a Direção Geral pode conceder ou alterar isenções.");
            }
            cmp.setTipoIsencao(normalizado);
        }

        cmp.setValorPago(valorPago);
        return toResponse(campistaRepository.save(cmp));
    }

    public CampistaResponse toResponse(Campista c) {
        Edicao ed = c.getEdicao();
        BigDecimal pago = c.getValorPago() != null ? c.getValorPago() : BigDecimal.ZERO;
        BigDecimal taxaBase = ed.getTaxaCampista() != null ? ed.getTaxaCampista() : BigDecimal.ZERO;
        String tipoIsencao = (c.getTipoIsencao() != null && !c.getTipoIsencao().isBlank())
                ? c.getTipoIsencao().trim().toUpperCase()
                : "NENHUMA";

        boolean isentoTaxa = "TAXA".equals(tipoIsencao) || "AMBOS".equals(tipoIsencao);
        BigDecimal taxaEfetiva = isentoTaxa ? BigDecimal.ZERO : taxaBase;

        String statusPagamento;
        if (isentoTaxa && pago.compareTo(BigDecimal.ZERO) == 0) {
            statusPagamento = "ISENTO";
        } else if (pago.compareTo(taxaEfetiva) >= 0) {
            statusPagamento = "PAGO";
        } else if (pago.compareTo(BigDecimal.ZERO) > 0) {
            statusPagamento = "PARCIAL";
        } else {
            statusPagamento = "PENDENTE";
        }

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
                tipoIsencao,
                pago,
                statusPagamento
        );
    }
}