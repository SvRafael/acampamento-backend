package br.com.acampamento.acampamento_backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(name = "nome_completo", nullable = false, length = 160)
    private String nomeCompleto;

    @Column(nullable = false, length = 1)
    private String sexo;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 20)
    private String whatsapp;

    @Column(name = "tamanho_camiseta", length = 10)
    private String tamanhoCamiseta;

    @Column(length = 80)
    private String instagram;

    @Column(length = 100)
    private String profissao;

    @Column(name = "tipo_sanguineo", length = 5)
    private String tipoSanguineo;

    private String alergias;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    @Builder.Default
    private List<String> sacramentos = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cursos_santo_andre", nullable = false)
    @Builder.Default
    private List<String> cursosSantoAndre = new ArrayList<>();

    @Column(name = "modalidade_nivel_maximo", length = 50)
    private String modalidadeNivelMaximo;

    @Column(name = "concluiu_casais", nullable = false)
    @Builder.Default
    private Boolean concluiuCasais = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "historico_equipes_legado", nullable = false)
    @Builder.Default
    private List<String> historicoEquipesLegado = new ArrayList<>();

    private String talentos;

    @Column(name = "token_atualizacao", unique = true, length = 80)
    private String tokenAtualizacao;

    @Column(name = "uso_imagem_aceito", nullable = false)
    @Builder.Default
    private Boolean usoImagemAceito = false;

    @Column(name = "lgpd_aceito", nullable = false)
    @Builder.Default
    private Boolean lgpdAceito = true;

    @Column(name = "data_aceite_termos")
    private Instant dataAceiteTermos;

    @ManyToMany
    @JoinTable(
            name = "pessoa_paroquia",
            joinColumns = @JoinColumn(name = "pessoa_id"),
            inverseJoinColumns = @JoinColumn(name = "paroquia_id")
    )
    @Builder.Default
    private Set<Paroquia> paroquiasVinculadas = new HashSet<>();

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    void prePersist() {
        Instant agora = Instant.now();
        if (criadoEm == null) criadoEm = agora;
        if (atualizadoEm == null) atualizadoEm = agora;
        if (tokenAtualizacao == null) tokenAtualizacao = "tok-" + UUID.randomUUID();
    }

    @PreUpdate
    void preUpdate() {
        atualizadoEm = Instant.now();
    }
}