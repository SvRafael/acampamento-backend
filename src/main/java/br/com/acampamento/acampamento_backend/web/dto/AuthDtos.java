package br.com.acampamento.acampamento_backend.web.dto;

import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.UUID;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String senha
    ) {}

    public record OnboardingSaasRequest(
            String paroquiaIdExistente,
            String novaParoquiaNome,
            String novaParoquiaCidade,
            String novaParoquiaDiocese,
            PlanoSaas planoSelecionado,
            CicloCobrancaSaas cicloCobranca,
            @NotBlank String nomeFrente,
            String requisitoCodigo,
            String descricaoFrente,
            @NotBlank @Email String email,
            @NotBlank String senha,
            boolean confirmarUpgradeSeNecessario
    ) {}

    public record AuthResponse(
            String token,
            UUID usuarioId,
            String nomeUsuario,
            String email,
            UUID paroquiaId,
            String paroquiaNome,
            String modalidadeAtiva,
            PlanoSaas plano,
            Integer limiteFrentes,
            StatusAssinaturaSaas statusAssinatura,
            long diasRestantesTrial,
            boolean superAdmin
    ) {
        public AuthResponse(
                String token,
                UUID usuarioId,
                String nomeUsuario,
                String email,
                UUID paroquiaId,
                String paroquiaNome,
                String modalidadeAtiva,
                PlanoSaas plano,
                Integer limiteFrentes,
                StatusAssinaturaSaas statusAssinatura,
                long diasRestantesTrial
        ) {
            this(
                    token, usuarioId, nomeUsuario, email, paroquiaId, paroquiaNome,
                    modalidadeAtiva, plano, limiteFrentes, statusAssinatura,
                    diasRestantesTrial, false
            );
        }
    }

    public record ModalidadeResumoDto(
            UUID id,
            String codigo,
            String label,
            String requisitoCodigo,
            String descricao
    ) {}

    public record ParoquiaPublicaDto(
            UUID id,
            String nome,
            String cidade,
            String diocese,
            PlanoSaas plano,
            Integer limiteFrentes,
            List<ModalidadeResumoDto> frentes
    ) {}

    public record UpgradePlanoRequest(
            PlanoSaas novoPlano
    ) {}

    public record ConfigRecebimentoRequest(
            String gateway,
            String chavePix,
            String apiToken,
            Boolean repassarTaxaCartao,
            Integer maxParcelasCartao
    ) {}
}