package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PessoaRepository extends JpaRepository<Pessoa, UUID> {
    Optional<Pessoa> findByCpf(String cpf);

    @Query("SELECT DISTINCT p FROM Pessoa p JOIN p.paroquiasVinculadas par WHERE par.id = :paroquiaId ORDER BY p.nomeCompleto ASC")
    List<Pessoa> findAllByParoquiaId(@Param("paroquiaId") UUID paroquiaId);
}