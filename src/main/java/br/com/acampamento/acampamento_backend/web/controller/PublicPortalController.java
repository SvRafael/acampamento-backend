package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.CampistaService;
import br.com.acampamento.acampamento_backend.service.InscricaoPublicaService;
import br.com.acampamento.acampamento_backend.service.PagamentoOnlineService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.InscricaoEquipeResponse;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/public/edicoes/{edicaoId}")
@RequiredArgsConstructor
public class PublicPortalController {

    private final InscricaoPublicaService inscricaoPublicaService;
    private final CampistaService campistaService;
    private final PagamentoOnlineService pagamentoOnlineService;

    @GetMapping
    public ResponseEntity<EdicaoPublicaResponse> obterEdicaoPublica(@PathVariable UUID edicaoId) {
        return ResponseEntity.ok(inscricaoPublicaService.obterDadosPublicosEdicao(edicaoId));
    }

    @PostMapping("/campistas")
    public ResponseEntity<CampistaResponse> inscreverCampista(
            @PathVariable UUID edicaoId,
            @Valid @RequestBody CampistaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(campistaService.inscreverCampistaPublico(edicaoId, request));
    }

    @PostMapping("/equipe")
    public ResponseEntity<InscricaoEquipeResponse> inscreverEquipe(
            @PathVariable UUID edicaoId,
            @Valid @RequestBody InscricaoEquipePublicaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscricaoPublicaService.inscreverServoPublico(edicaoId, request));
    }

    @GetMapping("/pagamentos")
    public ResponseEntity<List<ItemInscricaoPagamentoDto>> consultarPagamentosPorCpf(
            @PathVariable UUID edicaoId,
            @RequestParam String cpf
    ) {
        return ResponseEntity.ok(pagamentoOnlineService.consultarInscricoesPorCpf(edicaoId, cpf));
    }

    @PostMapping("/pagamentos")
    public ResponseEntity<ComprovantePagamentoResponse> criarPagamento(
            @PathVariable UUID edicaoId,
            @Valid @RequestBody CriarPagamentoPublicoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagamentoOnlineService.criarPagamentoPublico(edicaoId, request));
    }

    @PostMapping("/pagamentos/{gatewayTxId}/verificar")
    public ResponseEntity<ComprovantePagamentoResponse> verificarPagamentoPublico(
            @PathVariable UUID edicaoId,
            @PathVariable String gatewayTxId
    ) {
        return ResponseEntity.ok(pagamentoOnlineService.consultarEConfirmarNoGateway(edicaoId, gatewayTxId));
    }
    
}