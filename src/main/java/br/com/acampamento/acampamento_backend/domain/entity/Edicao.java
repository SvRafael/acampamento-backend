package br.com.acampamento.acampamento_backend.domain.entity;

import br.com.acampamento.acampamento_backend.domain.enums.StatusEdicao;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "edicoes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Edicao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paroquia_id", nullable = false)
    private Paroquia paroquia;

    @Column(name = "modalidade_codigo", nullable = false, length = 50)
    private String modalidadeCodigo;

    @Column(nullable = false, length = 140)
    private String nome;

    @Column(name = "local_evento", length = 180)
    private String localEvento;

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "taxa_campista", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal taxaCampista = BigDecimal.ZERO;

    @Column(name = "taxa_equipe", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal taxaEquipe = BigDecimal.ZERO;

    @Column(name = "valor_camiseta_tema", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal valorCamisetaTema = BigDecimal.ZERO;

    @Column(name = "valor_camiseta_servir", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal valorCamisetaServir = BigDecimal.ZERO;

    @Column(name = "limite_faltas", nullable = false)
    @Builder.Default
    private Integer limiteFaltas = 2;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private StatusEdicao status = StatusEdicao.INSCRICOES_ABERTAS;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "datas_formacoes", nullable = false)
    @Builder.Default
    private List<String> datasFormacoes = new ArrayList<>();

    @Column(name = "inscricoes_pausadas", nullable = false)
    @Builder.Default
    private Boolean inscricoesPausadas = false;

    @Column(name = "encerrado_em")
    private Instant encerradoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

@PrePersist
    void prePersist() {
        if (criadoEm == null) criadoEm = Instant.now();
        if (valorCamisetaTema == null) valorCamisetaTema = BigDecimal.ZERO;
        if (valorCamisetaServir == null) valorCamisetaServir = BigDecimal.ZERO;
        if (inscricoesPausadas == null) inscricoesPausadas = false;
    }
}