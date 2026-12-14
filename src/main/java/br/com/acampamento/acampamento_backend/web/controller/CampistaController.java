package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.CampistaService;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CampistaController {

    private final CampistaService campistaService;

    @GetMapping("/edicoes/{edicaoId}/campistas")
    public ResponseEntity<List<CampistaResponse>> listarDaEdicao(@PathVariable UUID edicaoId) {
        return ResponseEntity.ok(campistaService.listarCampistasDaEdicao(edicaoId));
    }

    @GetMapping("/campistas")
    public ResponseEntity<List<CampistaResponse>> listarDaParoquia() {
        return ResponseEntity.ok(campistaService.listarCampistasDaParoquia());
    }

    @PatchMapping("/campistas/{campistaId}/pagamento")
    public ResponseEntity<CampistaResponse> atualizarPagamento(
            @PathVariable UUID campistaId,
            @Valid @RequestBody AtualizarPagamentoCampistaRequest request
    ) {
        return ResponseEntity.ok(
                campistaService.atualizarPagamentoCampista(
                        campistaId,
                        request.valorPago(),
                        request.tipoIsencao()
                )
        );
    }
}