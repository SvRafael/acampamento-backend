package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.PagamentoOnline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PagamentoOnlineRepository extends JpaRepository<PagamentoOnline, UUID> {
    Optional<PagamentoOnline> findByGatewayTxId(String gatewayTxId);
}