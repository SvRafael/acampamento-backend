package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ModalidadeParoquiaRepository extends JpaRepository<ModalidadeParoquia, UUID> {
    List<ModalidadeParoquia> findByParoquiaIdOrderByCriadoEmAsc(UUID paroquiaId);
    Optional<ModalidadeParoquia> findByParoquiaIdAndCodigo(UUID paroquiaId, String codigo);
    long countByParoquiaId(UUID paroquiaId);
}