package br.com.acampamento.acampamento_backend.domain.entity;

import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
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

    @Column(nullable = false, length = 160)
    private String nome;

    @Column(nullable = false, length = 100)
    private String cidade;

    @Column(length = 120)
    private String diocese;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private PlanoSaas plano = PlanoSaas.PAROQUIA_COMPLETA;

    @Column(name = "limite_frentes")
    private Integer limiteFrentes;

    @Column(name = "gateway_pagamento", length = 30)
    @Builder.Default
    private String gatewayPagamento = "ASAAS";

    @Column(name = "chave_pix", length = 160)
    private String chavePix;

    @Column(name = "gateway_api_token")
    private String gatewayApiToken;

    @Column(name = "repassar_taxa_cartao", nullable = false)
    @Builder.Default
    private Boolean repassarTaxaCartao = true;

    @Column(name = "max_parcelas_cartao", nullable = false)
    @Builder.Default
    private Integer maxParcelasCartao = 6;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    void prePersist() {
        Instant agora = Instant.now();
        if (criadoEm == null) criadoEm = agora;
        if (atualizadoEm == null) atualizadoEm = agora;
    }

    @PreUpdate
    void preUpdate() {
        atualizadoEm = Instant.now();
    }
}