package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.UsuarioDirecao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UsuarioDirecaoRepository extends JpaRepository<UsuarioDirecao, UUID> {
    Optional<UsuarioDirecao> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}