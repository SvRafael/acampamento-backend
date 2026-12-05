package br.com.acampamento.acampamento_backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "equipes_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipeConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paroquia_id", nullable = false)
    private Paroquia paroquia;

    @Column(name = "modalidade_codigo", nullable = false, length = 50)
    private String modalidadeCodigo;

    @Column(nullable = false, length = 60)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 60)
    @Builder.Default
    private String icone = "mdi-account-group";

    @Column(nullable = false)
    @Builder.Default
    private Integer ordem = 1;
}