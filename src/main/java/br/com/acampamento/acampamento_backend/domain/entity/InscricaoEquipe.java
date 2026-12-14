package br.com.acampamento.acampamento_backend.domain.entity;

import br.com.acampamento.acampamento_backend.domain.enums.FuncaoEquipe;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "inscricoes_equipe")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InscricaoEquipe {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicao_id", nullable = false)
    private Edicao edicao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pessoa_id", nullable = false)
    private Pessoa pessoa;

    @Column(name = "equipe_alocada", length = 60)
    private String equipeAlocada;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FuncaoEquipe funcao = FuncaoEquipe.SERVO;

    @Column(name = "servindo_outro_acampamento", nullable = false)
    @Builder.Default
    private Boolean servindoOutroAcampamento = false;

    @Column(name = "qual_outro_acampamento", length = 140)
    private String qualOutroAcampamento;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "indisponibilidade_datas", nullable = false)
    @Builder.Default
    private List<String> indisponibilidadeDatas = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    @Builder.Default
    private Map<String, String> presencas = new HashMap<>();

    @Column(name = "valor_pago", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal valorPago = BigDecimal.ZERO;

    @Column(name = "tamanho_camiseta_tema", nullable = false, length = 30)
    @Builder.Default
    private String tamanhoCamisetaTema = "NAO_COMPRAR";

    @Column(name = "tamanho_camiseta_servir", nullable = false, length = 30)
    @Builder.Default
    private String tamanhoCamisetaServir = "NAO_COMPRAR";

    @Column(name = "tipo_isencao", nullable = false, length = 20)
    @Builder.Default
    private String tipoIsencao = "NENHUMA";

    @Column(name = "valor_total_devido", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal valorTotalDevido = BigDecimal.ZERO;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void prePersist() {
        if (criadoEm == null) criadoEm = Instant.now();
        if (tamanhoCamisetaTema == null || tamanhoCamisetaTema.isBlank()) {
            tamanhoCamisetaTema = "NAO_COMPRAR";
        }
        if (tamanhoCamisetaServir == null || tamanhoCamisetaServir.isBlank()) {
            tamanhoCamisetaServir = "NAO_COMPRAR";
        }
        if (tipoIsencao == null || tipoIsencao.isBlank()) {
            tipoIsencao = "NENHUMA";
        }
        if (valorTotalDevido == null || valorTotalDevido.compareTo(BigDecimal.ZERO) == 0) {
            recalcularValorTotalDevido();
        }
    }

    public static boolean comprouCamiseta(String tamanho) {
        return tamanho != null
            && !tamanho.isBlank()
            && !"NAO_COMPRAR".equalsIgnoreCase(tamanho.trim());
    }

    public BigDecimal recalcularValorTotalDevido() {
        if (this.edicao == null) {
            return this.valorTotalDevido != null ? this.valorTotalDevido : BigDecimal.ZERO;
        }

        String isencao = (this.tipoIsencao != null && !this.tipoIsencao.isBlank())
            ? this.tipoIsencao.trim().toUpperCase()
            : "NENHUMA";

        boolean isentoTaxa = "TAXA".equals(isencao) || "AMBOS".equals(isencao);
        boolean isentoCamiseta = "CAMISETA".equals(isencao) || "AMBOS".equals(isencao);

        BigDecimal total = (!isentoTaxa && this.edicao.getTaxaEquipe() != null)
            ? this.edicao.getTaxaEquipe()
            : BigDecimal.ZERO;

        if (!isentoCamiseta) {
            if (comprouCamiseta(this.tamanhoCamisetaTema) && this.edicao.getValorCamisetaTema() != null) {
                total = total.add(this.edicao.getValorCamisetaTema());
            }

            if (comprouCamiseta(this.tamanhoCamisetaServir) && this.edicao.getValorCamisetaServir() != null) {
                total = total.add(this.edicao.getValorCamisetaServir());
            }
        }

        this.valorTotalDevido = total;
        return total;
    }
}