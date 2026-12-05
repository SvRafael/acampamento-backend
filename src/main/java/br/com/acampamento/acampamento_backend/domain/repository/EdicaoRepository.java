package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EdicaoRepository extends JpaRepository<Edicao, UUID> {
    List<Edicao> findByParoquiaIdAndModalidadeCodigoOrderByDataInicioDesc(UUID paroquiaId, String modalidadeCodigo);
    Optional<Edicao> findByIdAndParoquiaId(UUID id, UUID paroquiaId);
}