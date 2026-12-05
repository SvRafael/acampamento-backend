package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.InscricaoEquipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InscricaoEquipeRepository extends JpaRepository<InscricaoEquipe, UUID> {
    List<InscricaoEquipe> findByEdicaoId(UUID edicaoId);
    List<InscricaoEquipe> findByPessoaId(UUID pessoaId);
    Optional<InscricaoEquipe> findByEdicaoIdAndPessoaId(UUID edicaoId, UUID pessoaId);
}