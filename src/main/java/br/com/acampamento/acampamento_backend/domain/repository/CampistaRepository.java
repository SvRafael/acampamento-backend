package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.Campista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampistaRepository extends JpaRepository<Campista, UUID> {
    List<Campista> findByEdicaoIdOrderByNumeroInscricaoAsc(UUID edicaoId);
    List<Campista> findByParoquiaIdOrderByCriadoEmDesc(UUID paroquiaId);
    List<Campista> findByCpf(String cpf);
    Optional<Campista> findByEdicaoIdAndCpf(UUID edicaoId, String cpf);
    int countByEdicaoId(UUID edicaoId);
}