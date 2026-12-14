package br.com.acampamento.acampamento_backend.domain.entity;

import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "paroquias")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Paroquia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String cidade;

    @Column(length = 120)
    private String diocese;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    @Builder.Default
    private PlanoSaas plano = PlanoSaas.PAROQUIA_COMPLETA;

    @Column(name = "limite_frentes")
    private Integer limiteFrentes;

    // ==================== ASSINATURA SAAS (PARÓQUIA -> PLATAFORMA) ====================

    @Enumerated(EnumType.STRING)
    @Column(name = "status_assinatura", length = 30)
    @Builder.Default
    private StatusAssinaturaSaas statusAssinatura = StatusAssinaturaSaas.TRIAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "ciclo_cobranca", length = 20)
    @Builder.Default
    private CicloCobrancaSaas cicloCobranca = CicloCobrancaSaas.ANUAL;

    @Column(name = "trial_inicio_em")
    private Instant trialInicioEm;

    @Column(name = "trial_expira_em")
    private Instant trialExpiraEm;

    @Column(name = "assinatura_valida_ate")
    private Instant assinaturaValidaAte;

    @Column(name = "saas_customer_id", length = 100)
    private String saasCustomerId;

    @Column(name = "saas_subscription_id", length = 100)
    private String saasSubscriptionId;

    // ==================== RECEBIMENTO DA PARÓQUIA (CAMPISTAS/EQUIPE -> PARÓQUIA) ====================

    @Column(length = 40)
    @Builder.Default
    private String gateway = "PIX_MANUAL";

    @Column(name = "chave_pix", length = 120)
    private String chavePix;

    @JsonIgnore
    @Column(name = "api_token", length = 255)
    private String apiToken;

    @Column(name = "max_parcelas_cartao")
    @Builder.Default
    private Integer maxParcelasCartao = 3;

    @Column(name = "repassar_taxa_cartao")
    @Builder.Default
    private Boolean repassarTaxaCartao = false;

    @Builder.Default
    @OneToMany(mappedBy = "paroquia", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ModalidadeParoquia> frentes = new ArrayList<>();

    @Column(name = "criado_em", updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    @PrePersist
    public void prePersist() {
        Instant agora = Instant.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
        if (this.statusAssinatura == null) {
            iniciarTrialDe5Dias();
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.atualizadoEm = Instant.now();
    }

    // ==================== ALIASES DE COMPATIBILIDADE ====================

    @JsonIgnore
    public String getGatewayPagamento() {
        return this.gateway;
    }

    public void setGatewayPagamento(String gatewayPagamento) {
        this.gateway = gatewayPagamento;
    }

    @JsonIgnore
    public String getGatewayApiToken() {
        return this.apiToken;
    }

    public void setGatewayApiToken(String gatewayApiToken) {
        this.apiToken = gatewayApiToken;
    }

    // ==================== MÉTODOS DE DOMÍNIO DO TRIAL / ASSINATURA ====================

    public void iniciarTrialDe5Dias() {
        Instant agora = Instant.now();
        this.statusAssinatura = StatusAssinaturaSaas.TRIAL;
        this.trialInicioEm = agora;
        this.trialExpiraEm = agora.plus(5, ChronoUnit.DAYS);
    }

    public boolean isAcessoEscritaLiberado() {
        Instant agora = Instant.now();
        if (this.statusAssinatura == StatusAssinaturaSaas.ATIVA) {
            return this.assinaturaValidaAte == null || agora.isBefore(this.assinaturaValidaAte);
        }
        if (this.statusAssinatura == StatusAssinaturaSaas.TRIAL) {
            return this.trialExpiraEm != null && agora.isBefore(this.trialExpiraEm);
        }
        return false;
    }

    public long getDiasRestantesTrial() {
        if (this.statusAssinatura != StatusAssinaturaSaas.TRIAL || this.trialExpiraEm == null) {
            return 0L;
        }
        long segundosRestantes = Duration.between(Instant.now(), this.trialExpiraEm).getSeconds();
        if (segundosRestantes <= 0) return 0L;
        return (long) Math.ceil(segundosRestantes / 86400.0);
    }
}