package br.com.acampamento.acampamento_backend.domain.repository;

import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ParoquiaRepository extends JpaRepository<Paroquia, UUID> {
}