package br.com.acampamento.acampamento_backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "modalidades_paroquia")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModalidadeParoquia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paroquia_id", nullable = false)
    private Paroquia paroquia;

    @Column(nullable = false, length = 50)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String label;

    @Column(name = "requisito_codigo", length = 50)
    private String requisitoCodigo;

    @Column(length = 255)
    private String descricao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void prePersist() {
        if (criadoEm == null) criadoEm = Instant.now();
    }
}