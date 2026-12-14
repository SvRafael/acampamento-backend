package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.PagamentoOnline;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PagamentoOnlineRepository extends JpaRepository<PagamentoOnline, UUID> {
    @EntityGraph(attributePaths = {"edicao", "edicao.paroquia"})
    Optional<PagamentoOnline> findByGatewayTxId(String gatewayTxId);
}