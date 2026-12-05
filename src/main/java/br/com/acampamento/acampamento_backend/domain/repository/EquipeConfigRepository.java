package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.EquipeConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EquipeConfigRepository extends JpaRepository<EquipeConfig, UUID> {
    List<EquipeConfig> findByParoquiaIdAndModalidadeCodigoOrderByOrdemAsc(UUID paroquiaId, String modalidadeCodigo);
    Optional<EquipeConfig> findByParoquiaIdAndModalidadeCodigoAndCodigo(UUID paroquiaId, String modalidadeCodigo, String codigo);
    void deleteByParoquiaIdAndModalidadeCodigo(UUID paroquiaId, String modalidadeCodigo);
}