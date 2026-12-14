package br.com.acampamento.acampamento_backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "campistas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Campista {

    public record MedicamentoContinuo(
            String nome,
            String tipoUso,
            String horario,
            String observacao,
            String manha,
            String tarde,
            String noite
    ) implements Serializable {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paroquia_id", nullable = false)
    private Paroquia paroquia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicao_id", nullable = false)
    private Edicao edicao;

    @Column(name = "numero_inscricao", nullable = false)
    private Integer numeroInscricao;

    @Column(name = "nome_completo", nullable = false, length = 160)
    private String nomeCompleto;

    @Column(length = 11)
    private String cpf;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(nullable = false, length = 1)
    private String sexo;

    @Column(name = "celular_campista", length = 20)
    private String celularCampista;

    @Column(name = "rede_social", length = 80)
    private String redeSocial;

    @Column(name = "nome_pai", length = 160)
    private String nomePai;

    @Column(name = "nome_mae", length = 160)
    private String nomeMae;

    @Column(name = "responsavel_nome", nullable = false, length = 160)
    private String responsavelNome;

    @Column(name = "responsavel_rg", nullable = false, length = 30)
    private String responsavelRg;

    @Column(name = "telefone_responsavel", nullable = false, length = 20)
    private String telefoneResponsavel;

    @Column(length = 140)
    private String escola;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    @Builder.Default
    private List<String> sacramentos = new ArrayList<>();

    @Column(name = "fez_mirim", nullable = false)
    @Builder.Default
    private Boolean fezMirim = false;

    @Column(name = "tamanho_camiseta", length = 10)
    private String tamanhoCamiseta;

    @Column(name = "familiar_trabalhando", length = 160)
    private String familiarTrabalhando;

    @Column(name = "possui_alerta_medico", nullable = false)
    @Builder.Default
    private Boolean possuiAlertaMedico = false;

    @Column(name = "descricao_medica")
    private String descricaoMedica;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "medicamentos_continuos", nullable = false)
    @Builder.Default
    private List<MedicamentoContinuo> medicamentosContinuos = new ArrayList<>();

    @Column(name = "uso_imagem_aceito", nullable = false)
    @Builder.Default
    private Boolean usoImagemAceito = false;

    @Column(name = "autorizacao_lgpd_aceita", nullable = false)
    @Builder.Default
    private Boolean autorizacaoLgpdAceita = true;

    @Column(name = "data_aceite_termos")
    private Instant dataAceiteTermos;

    @Column(name = "tipo_isencao", nullable = false, length = 20)
    @Builder.Default
    private String tipoIsencao = "NENHUMA";

    @Column(name = "valor_pago", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal valorPago = BigDecimal.ZERO;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void prePersist() {
        if (criadoEm == null) criadoEm = Instant.now();
        if (tipoIsencao == null || tipoIsencao.isBlank()) tipoIsencao = "NENHUMA";
    }
}