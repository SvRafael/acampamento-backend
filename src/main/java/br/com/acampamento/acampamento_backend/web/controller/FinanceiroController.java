package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.FinanceiroService;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/edicoes/{edicaoId}")
@RequiredArgsConstructor
public class FinanceiroController {

    private final FinanceiroService financeiroService;

    @GetMapping("/movimentacoes")
    public ResponseEntity<List<MovimentacaoResponse>> listarMovimentacoes(@PathVariable UUID edicaoId) {
        return ResponseEntity.ok(financeiroService.listarMovimentacoes(edicaoId));
    }

    @PostMapping("/movimentacoes")
    public ResponseEntity<MovimentacaoResponse> adicionarMovimentacao(
            @PathVariable UUID edicaoId,
            @Valid @RequestBody MovimentacaoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(financeiroService.adicionarMovimentacao(edicaoId, request));
    }

    @GetMapping("/resumo-financeiro")
    public ResponseEntity<ResumoFinanceiroResponse> obterResumo(@PathVariable UUID edicaoId) {
        return ResponseEntity.ok(financeiroService.obterResumoFinanceiro(edicaoId));
    }
}