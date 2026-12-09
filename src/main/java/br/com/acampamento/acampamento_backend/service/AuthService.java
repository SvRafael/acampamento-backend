package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.entity.UsuarioDirecao;
import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.UsuarioDirecaoRepository;
import br.com.acampamento.acampamento_backend.security.JwtService;
import br.com.acampamento.acampamento_backend.security.TenantPrincipal;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioDirecaoRepository usuarioRepository;
    private final ParoquiaRepository paroquiaRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final EquipePadraoSeedHelper equipeSeedHelper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public List<ParoquiaPublicaDto> listarParoquiasPublicas() {
        return paroquiaRepository.findAll().stream()
                .map(p -> new ParoquiaPublicaDto(
                        p.getId(),
                        p.getNome(),
                        p.getCidade(),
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
                ))
                .toList();
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        UsuarioDirecao usuario = usuarioRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new IllegalArgumentException("E-mail ou senha inválidos."));

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new IllegalStateException("Usuário da direção desativado.");
        }

        if (!passwordEncoder.matches(req.senha(), usuario.getSenhaHash())) {
            throw new IllegalArgumentException("E-mail ou senha inválidos.");
        }

        Paroquia paroquia = usuario.getParoquia();
        if (req.paroquiaIdSelecionada() != null && !paroquia.getId().equals(req.paroquiaIdSelecionada())) {
            throw new IllegalArgumentException("Este e-mail não pertence à paróquia selecionada.");
        }
        if (req.modalidade() != null && !req.modalidade().isBlank()
                && !usuario.getModalidadeCodigo().equalsIgnoreCase(req.modalidade())) {
            throw new IllegalArgumentException("Este e-mail pertence à direção de " + usuario.getModalidadeCodigo() + ".");
        }

        equipeSeedHelper.criarEquipesPadraoSeVazio(paroquia, usuario.getModalidadeCodigo());
        return gerarAuthResponse(usuario, paroquia);
    }

    @Transactional
    public AuthResponse onboardingSaas(OnboardingSaasRequest req) {
        if (usuarioRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new IllegalArgumentException("Já existe uma direção cadastrada com este e-mail.");
        }

        Paroquia paroquia;
        boolean novaParoquia = req.paroquiaIdExistente() == null
                || req.paroquiaIdExistente().isBlank()
                || "NOVA_PAROQUIA".equalsIgnoreCase(req.paroquiaIdExistente());

        if (novaParoquia) {
            if (req.novaParoquiaNome() == null || req.novaParoquiaNome().isBlank()
                    || req.novaParoquiaCidade() == null || req.novaParoquiaCidade().isBlank()) {
                throw new IllegalArgumentException("Informe o nome e a cidade da nova paróquia.");
            }

            PlanoSaas planoEscolhido = req.planoSelecionado() != null
                    ? req.planoSelecionado()
                    : PlanoSaas.PAROQUIA_COMPLETA;

            CicloCobrancaSaas cicloEscolhido = req.cicloCobranca() != null
                    ? req.cicloCobranca()
                    : CicloCobrancaSaas.ANUAL;

            Paroquia nova = Paroquia.builder()
                    .nome(req.novaParoquiaNome().trim())
                    .cidade(req.novaParoquiaCidade().trim())
                    .plano(planoEscolhido)
                    .limiteFrentes(planoEscolhido.getLimiteFrentes())
                    .cicloCobranca(cicloEscolhido)
                    .build();

            nova.iniciarTrialDe5Dias();
            paroquia = paroquiaRepository.save(nova);
        } else {
            UUID paroquiaId = UUID.fromString(req.paroquiaIdExistente());
            paroquia = paroquiaRepository.findById(paroquiaId)
                    .orElseThrow(() -> new IllegalArgumentException("Paróquia selecionada não encontrada."));

            long frentesAtuais = modalidadeRepository.countByParoquiaId(paroquia.getId());
            if (paroquia.getPlano() == PlanoSaas.FRENTE_UNICA && frentesAtuais >= 1) {
                if (!req.confirmarUpgradeSeNecessario()) {
                    throw new IllegalStateException(
                            "Esta paróquia está no plano Frente Única (1/1). Confirme o upgrade para Paróquia Completa."
                    );
                }
                paroquia.setPlano(PlanoSaas.PAROQUIA_COMPLETA);
                paroquia.setLimiteFrentes(PlanoSaas.PAROQUIA_COMPLETA.getLimiteFrentes());
                paroquiaRepository.save(paroquia);
            }
        }

        String codigoModalidade = gerarSlug(req.nomeFrente());
        if (modalidadeRepository.findByParoquiaIdAndCodigo(paroquia.getId(), codigoModalidade).isPresent()) {
            throw new IllegalArgumentException("A frente '" + req.nomeFrente() + "' já está cadastrada nesta paróquia.");
        }

        modalidadeRepository.save(ModalidadeParoquia.builder()
                .paroquia(paroquia)
                .codigo(codigoModalidade)
                .label(req.nomeFrente().trim())
                .requisitoCodigo(req.requisitoCodigo() != null && !req.requisitoCodigo().isBlank()
                        ? req.requisitoCodigo()
                        : null)
                .descricao(req.descricaoFrente() != null && !req.descricaoFrente().isBlank()
                        ? req.descricaoFrente().trim()
                        : "Frente cadastrada na assinatura SaaS")
                .build());

        equipeSeedHelper.criarEquipesPadraoSeVazio(paroquia, codigoModalidade);

        UsuarioDirecao usuario = usuarioRepository.save(UsuarioDirecao.builder()
                .paroquia(paroquia)
                .modalidadeCodigo(codigoModalidade)
                .nome("Direção " + req.nomeFrente().trim())
                .email(req.email().trim().toLowerCase())
                .senhaHash(passwordEncoder.encode(req.senha()))
                .ativo(true)
                .build());

        return gerarAuthResponse(usuario, paroquia);
    }

    private AuthResponse gerarAuthResponse(UsuarioDirecao usuario, Paroquia paroquia) {
        TenantPrincipal principal = new TenantPrincipal(
                usuario.getId(),
                paroquia.getId(),
                usuario.getModalidadeCodigo(),
                usuario.getEmail()
        );
        String token = jwtService.gerarToken(principal);

        return new AuthResponse(
                token,
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                paroquia.getId(),
                paroquia.getNome() + " - " + paroquia.getCidade(),
                usuario.getModalidadeCodigo(),
                paroquia.getPlano(),
                paroquia.getLimiteFrentes(),
                paroquia.getStatusAssinatura(),
                paroquia.getDiasRestantesTrial()
        );
    }

    private String gerarSlug(String texto) {
        String semAcento = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toUpperCase().replaceAll("[^A-Z0-9]", "_");
    }
}