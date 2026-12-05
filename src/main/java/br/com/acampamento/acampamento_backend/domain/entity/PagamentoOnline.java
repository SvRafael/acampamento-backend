package br.com.acampamento.acampamento_backend.domain.entity;

import br.com.acampamento.acampamento_backend.domain.enums.StatusTransacaoOnline;
import br.com.acampamento.acampamento_backend.domain.enums.TipoInscricaoPagamento;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pagamentos_online")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagamentoOnline {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicao_id", nullable = false)
    private Edicao edicao;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_inscricao", nullable = false, length = 20)
    private TipoInscricaoPagamento tipoInscricao;

    @Column(name = "registro_id", nullable = false)
    private UUID registroId;

    @Column(nullable = false, length = 30)
    private String gateway;

    @Column(name = "gateway_tx_id", nullable = false, unique = true, length = 120)
    private String gatewayTxId;

    @Column(name = "protocolo_nsu", nullable = false, length = 60)
    private String protocoloNsu;

    @Column(name = "forma_pagamento", nullable = false, length = 40)
    private String formaPagamento;

    @Column(nullable = false)
    @Builder.Default
    private Integer parcelas = 1;

    @Column(name = "valor_liquido_paroquia", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorLiquidoParoquia;

    @Column(name = "valor_cobrado_pagador", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorCobradoPagador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private StatusTransacaoOnline status = StatusTransacaoOnline.AGUARDANDO;

    @Column(name = "confirmado_em")
    private Instant confirmadoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void prePersist() {
        if (criadoEm == null) criadoEm = Instant.now();
    }
}