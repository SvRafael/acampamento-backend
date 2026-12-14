package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.EdicaoService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/edicoes")
@RequiredArgsConstructor
public class EdicaoController {

    private final EdicaoService edicaoService;

    @GetMapping
    public ResponseEntity<List<EdicaoResponse>> listar() {
        return ResponseEntity.ok(edicaoService.listarEdicoesDaFrente());
    }

    @PostMapping
    public ResponseEntity<EdicaoResponse> criar(@Valid @RequestBody EdicaoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(edicaoService.criarEdicao(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EdicaoResponse> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody EdicaoRequest request
    ) {
        return ResponseEntity.ok(edicaoService.atualizarEdicao(id, request));
    }

    @PatchMapping("/{id}/pausa-inscricoes")
    public ResponseEntity<EdicaoResponse> alternarPausaInscricoes(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, Boolean> body
    ) {
        boolean pausadas = body != null && Boolean.TRUE.equals(body.get("pausadas"));
        return ResponseEntity.ok(edicaoService.alternarPausaInscricoes(id, pausadas));
    }

    @PostMapping("/{id}/finalizar")
    public ResponseEntity<FinalizarEdicaoResponse> finalizar(
            @PathVariable UUID id,
            @RequestBody(required = false) FinalizarEdicaoRequest request
    ) {
        FinalizarEdicaoRequest payload = request != null ? request : new FinalizarEdicaoRequest(true);
        return ResponseEntity.ok(edicaoService.finalizarEdicao(id, payload));
    }
}