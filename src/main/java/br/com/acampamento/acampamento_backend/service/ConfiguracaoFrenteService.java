package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.EquipeConfig;
import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.repository.EquipeConfigRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ModalidadeResumoDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConfiguracaoFrenteService {

    private final EquipeConfigRepository equipeConfigRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final ParoquiaRepository paroquiaRepository;
    private final EquipePadraoSeedHelper equipeSeedHelper;
    private final TenantContext tenantContext;

    @Transactional(readOnly = true)
    public List<EquipeConfigResponse> listarEquipes() {
        return equipeConfigRepository.findByParoquiaIdAndModalidadeCodigoOrderByOrdemAsc(
                        tenantContext.getParoquiaId(),
                        tenantContext.getModalidadeCodigo()
                ).stream()
                .map(e -> new EquipeConfigResponse(e.getId(), e.getCodigo(), e.getNome(), e.getIcone(), e.getOrdem()))
                .toList();
    }

    @Transactional
    public EquipeConfigResponse salvarEquipe(EquipeConfigRequest req) {
        if (req.nome() == null || req.nome().isBlank()) {
            throw new IllegalArgumentException("Informe o nome da equipe.");
        }

        UUID paroquiaId = tenantContext.getParoquiaId();
        String modalidade = tenantContext.getModalidadeCodigo();
        String codigoReq = req.codigo() != null ? req.codigo().trim() : "";

        if (!codigoReq.isEmpty()) {
            String codigoNormalizado = gerarSlug(codigoReq);
            var existenteOpt = equipeConfigRepository
                    .findByParoquiaIdAndModalidadeCodigoAndCodigo(paroquiaId, modalidade, codigoReq)
                    .or(() -> equipeConfigRepository.findByParoquiaIdAndModalidadeCodigoAndCodigo(
                            paroquiaId, modalidade, codigoNormalizado));

            if (existenteOpt.isPresent()) {
                EquipeConfig existente = existenteOpt.get();
                existente.setNome(req.nome().trim());
                if (req.icone() != null && !req.icone().isBlank()) {
                    existente.setIcone(req.icone().trim());
                }
                EquipeConfig salva = equipeConfigRepository.save(existente);
                return new EquipeConfigResponse(
                        salva.getId(), salva.getCodigo(), salva.getNome(), salva.getIcone(), salva.getOrdem()
                );
            }
        }

        Paroquia paroquia = paroquiaRepository.findById(paroquiaId)
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        int proximaOrdem = equipeConfigRepository
                .findByParoquiaIdAndModalidadeCodigoOrderByOrdemAsc(paroquiaId, modalidade)
                .size() + 1;

        String slugBase = !codigoReq.isEmpty() ? gerarSlug(codigoReq) : gerarSlug(req.nome());
        if (slugBase.isBlank()) {
            slugBase = "EQUIPE_" + (System.currentTimeMillis() % 10000);
        }

        String slugFinal = equipeConfigRepository
                .findByParoquiaIdAndModalidadeCodigoAndCodigo(paroquiaId, modalidade, slugBase)
                .isPresent()
                ? slugBase + "_" + (System.currentTimeMillis() % 10000)
                : slugBase;

        EquipeConfig nova = equipeConfigRepository.save(EquipeConfig.builder()
                .paroquia(paroquia)
                .modalidadeCodigo(modalidade)
                .codigo(slugFinal)
                .nome(req.nome().trim())
                .icone(req.icone() != null && !req.icone().isBlank() ? req.icone().trim() : "mdi-account-group")
                .ordem(proximaOrdem)
                .build());

        return new EquipeConfigResponse(nova.getId(), nova.getCodigo(), nova.getNome(), nova.getIcone(), nova.getOrdem());
    }

    @Transactional
    public void removerEquipe(String codigo) {
        EquipeConfig eq = equipeConfigRepository
                .findByParoquiaIdAndModalidadeCodigoAndCodigo(
                        tenantContext.getParoquiaId(),
                        tenantContext.getModalidadeCodigo(),
                        codigo
                )
                .orElseThrow(() -> new IllegalArgumentException("Equipe não encontrada."));
        equipeConfigRepository.delete(eq);
    }

    @Transactional
    public List<EquipeConfigResponse> restaurarEquipesPadrao() {
        UUID paroquiaId = tenantContext.getParoquiaId();
        String modalidade = tenantContext.getModalidadeCodigo();

        Paroquia paroquia = paroquiaRepository.findById(paroquiaId)
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        equipeConfigRepository.deleteByParoquiaIdAndModalidadeCodigo(paroquiaId, modalidade);
        equipeSeedHelper.criarEquipesPadraoSeVazio(paroquia, modalidade);
        return listarEquipes();
    }

    @Transactional
    public ModalidadeResumoDto salvarModalidadeParoquia(ModalidadeRequest req) {
        UUID paroquiaId = tenantContext.getParoquiaId();
        String modalidadeAtiva = tenantContext.getModalidadeCodigo();

        Paroquia paroquia = paroquiaRepository.findById(paroquiaId)
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));

        String slug = (req.codigo() != null && !req.codigo().isBlank())
                ? req.codigo().toUpperCase()
                : gerarSlug(req.label());

        var existenteOpt = modalidadeRepository.findByParoquiaIdAndCodigo(paroquiaId, slug);
        if (existenteOpt.isPresent()) {
            ModalidadeParoquia mod = existenteOpt.get();
            if (!mod.getCodigo().equalsIgnoreCase(modalidadeAtiva)) {
                throw new IllegalStateException("Você só pode editar as regras da sua própria frente (" + modalidadeAtiva + ").");
            }
            mod.setLabel(req.label().trim());
            mod.setRequisitoCodigo(req.requisitoCodigo() != null && !req.requisitoCodigo().isBlank()
                    ? req.requisitoCodigo()
                    : null);
            mod.setDescricao(req.descricao());
            ModalidadeParoquia salva = modalidadeRepository.save(mod);
            return new ModalidadeResumoDto(salva.getId(), salva.getCodigo(), salva.getLabel(), salva.getRequisitoCodigo(), salva.getDescricao());
        }

        long totalFrentes = modalidadeRepository.countByParoquiaId(paroquiaId);
        if (paroquia.getPlano() == PlanoSaas.FRENTE_UNICA && totalFrentes >= 1) {
            throw new IllegalStateException("Limite de 1 frente atingido no plano Frente Única. Faça o upgrade para Paróquia Completa.");
        }

        ModalidadeParoquia nova = modalidadeRepository.save(ModalidadeParoquia.builder()
                .paroquia(paroquia)
                .codigo(slug)
                .label(req.label().trim())
                .requisitoCodigo(req.requisitoCodigo() != null && !req.requisitoCodigo().isBlank()
                        ? req.requisitoCodigo()
                        : null)
                .descricao(req.descricao() != null ? req.descricao().trim() : "Frente cadastrada na paróquia")
                .build());

        return new ModalidadeResumoDto(nova.getId(), nova.getCodigo(), nova.getLabel(), nova.getRequisitoCodigo(), nova.getDescricao());
    }

    private String gerarSlug(String texto) {
        String semAcento = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toUpperCase().replaceAll("[^A-Z0-9]", "_");
    }
}