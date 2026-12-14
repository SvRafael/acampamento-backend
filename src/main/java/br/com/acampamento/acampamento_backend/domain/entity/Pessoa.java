package br.com.acampamento.acampamento_backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "pessoas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pessoa {

    public record MedicamentoItem(
            String nome,
            String tipoUso,
            String horario,
            String observacao
    ) implements Serializable {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 14)
    private String cpf;

    @Column(name = "nome_completo", nullable = false)
    private String nomeCompleto;

    @Column(nullable = false, length = 20)
    private String sexo;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 30)
    private String whatsapp;

    @Column(name = "tamanho_camiseta", length = 10)
    private String tamanhoCamiseta;

    private String instagram;

    private String profissao;

    @Column(name = "tipo_sanguineo", length = 10)
    private String tipoSanguineo;

    @Column(columnDefinition = "TEXT")
    private String alergias;

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "medicamentos", columnDefinition = "jsonb")
    private List<MedicamentoItem> medicamentos = new ArrayList<>();

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> sacramentos = new ArrayList<>();

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cursos_santo_andre", columnDefinition = "jsonb")
    private List<String> cursosSantoAndre = new ArrayList<>();

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "modalidades_concluidas", columnDefinition = "jsonb")
    private List<String> modalidadesConcluidas = new ArrayList<>();

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "historico_equipes_legado", columnDefinition = "jsonb")
    private List<String> historicoEquipesLegado = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String talentos;

    @Builder.Default
    @Column(name = "uso_imagem_aceito")
    private Boolean usoImagemAceito = false;

    @Builder.Default
    @Column(name = "lgpd_aceito")
    private Boolean lgpdAceito = false;

    @Column(name = "data_aceite_termos")
    private Instant dataAceiteTermos;

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "pessoas_paroquias",
            joinColumns = @JoinColumn(name = "pessoa_id"),
            inverseJoinColumns = @JoinColumn(name = "paroquia_id")
    )
    private Set<Paroquia> paroquiasVinculadas = new HashSet<>();

    @Column(name = "criado_em", updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    @PrePersist
    public void prePersist() {
        Instant agora = Instant.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    @PreUpdate
    public void preUpdate() {
        this.atualizadoEm = Instant.now();
    }

    // ==================== MÉTODOS DE DOMÍNIO ====================

    public void definirModalidadesConcluidas(Collection<String> codigos) {
        if (this.modalidadesConcluidas == null) {
            this.modalidadesConcluidas = new ArrayList<>();
        }
        this.modalidadesConcluidas.clear();
        if (codigos != null) {
            codigos.forEach(this::adicionarModalidadeConcluida);
        }
    }

    public void adicionarModalidadeConcluida(String codigo) {
        if (codigo == null || codigo.isBlank()) return;
        if (this.modalidadesConcluidas == null) {
            this.modalidadesConcluidas = new ArrayList<>();
        }
        String normalizado = codigo.trim().toUpperCase();
        if (!this.modalidadesConcluidas.contains(normalizado)) {
            this.modalidadesConcluidas.add(normalizado);
        }
    }
}