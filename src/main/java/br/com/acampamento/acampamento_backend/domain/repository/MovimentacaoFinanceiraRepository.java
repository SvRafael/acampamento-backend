package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.MovimentacaoFinanceira;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MovimentacaoFinanceiraRepository extends JpaRepository<MovimentacaoFinanceira, UUID> {
    List<MovimentacaoFinanceira> findByEdicaoIdOrderByDataMovimentacaoDesc(UUID edicaoId);
}