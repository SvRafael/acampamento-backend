package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ParoquiaService {

    private final ParoquiaRepository paroquiaRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final TenantContext tenantContext;

    @Transactional(readOnly = true)
    public ParoquiaPublicaDto obterMinhaParoquia() {
        Paroquia p = buscarParoquiaAutenticada();
        return toDto(p);
    }

    @Transactional
    public ParoquiaPublicaDto fazerUpgradePlano(UpgradePlanoRequest req) {
        Paroquia p = buscarParoquiaAutenticada();
        PlanoSaas destino = req.novoPlano() != null ? req.novoPlano() : PlanoSaas.PAROQUIA_COMPLETA;
        if (destino == PlanoSaas.FRENTE_UNICA) {
            throw new IllegalArgumentException("Selecione um plano superior para realizar o upgrade.");
        }

        p.setPlano(destino);
        p.setLimiteFrentes(null);
        paroquiaRepository.save(p);
        return toDto(p);
    }

    @Transactional
    public void atualizarConfigRecebimento(ConfigRecebimentoRequest req) {
        Paroquia p = buscarParoquiaAutenticada();
        if (req.gateway() != null) p.setGatewayPagamento(req.gateway());
        if (req.chavePix() != null) p.setChavePix(req.chavePix().trim());
        if (req.apiToken() != null && !req.apiToken().isBlank()) {
            p.setGatewayApiToken(req.apiToken().trim());
        }
        if (req.repassarTaxaCartao() != null) p.setRepassarTaxaCartao(req.repassarTaxaCartao());
        if (req.maxParcelasCartao() != null) p.setMaxParcelasCartao(req.maxParcelasCartao());
        paroquiaRepository.save(p);
    }

    private Paroquia buscarParoquiaAutenticada() {
        return paroquiaRepository.findById(tenantContext.getParoquiaId())
                .orElseThrow(() -> new IllegalStateException("Paróquia não encontrada."));
    }

    private ParoquiaPublicaDto toDto(Paroquia p) {
        return new ParoquiaPublicaDto(
                p.getId(),
                p.getNome(),
                p.getCidade(),
                p.getDiocese(),
                p.getPlano(),
                p.getLimiteFrentes(),
                modalidadeRepository.findByParoquiaIdOrderByCriadoEmAsc(p.getId()).stream()
                        .map(m -> new ModalidadeResumoDto(
                                m.getId(),
                                m.getCodigo(),
                                m.getLabel(),
                                m.getRequisitoCodigo(),
                                m.getDescricao()
                        ))
                        .toList()
        );
    }
}