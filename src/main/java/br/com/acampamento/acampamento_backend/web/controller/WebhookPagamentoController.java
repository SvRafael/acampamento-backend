package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.PagamentoOnlineService;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
public class WebhookPagamentoController {

    private final PagamentoOnlineService pagamentoOnlineService;

    @PostMapping("/pagamentos")
    public ResponseEntity<ComprovantePagamentoResponse> receberWebhook(
            @Valid @RequestBody WebhookPagamentoRequest request
    ) {
        return ResponseEntity.ok(pagamentoOnlineService.processarWebhook(request));
    }
}