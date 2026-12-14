package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.InscricaoPublicaService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.PessoaResponse;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.CadastroServoBancoGeralRequest;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ParoquiaPublicaServoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/public/paroquias/{paroquiaId}")
@RequiredArgsConstructor
public class PublicParoquiaController {

    private final InscricaoPublicaService inscricaoPublicaService;

    @GetMapping("/cadastro-servo")
    public ResponseEntity<ParoquiaPublicaServoResponse> obterDadosParoquia(
            @PathVariable UUID paroquiaId
    ) {
        return ResponseEntity.ok(inscricaoPublicaService.obterDadosPublicosParoquia(paroquiaId));
    }

    @PostMapping("/cadastro-servo")
    public ResponseEntity<PessoaResponse> cadastrarServoNoBancoGeral(
            @PathVariable UUID paroquiaId,
            @Valid @RequestBody CadastroServoBancoGeralRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscricaoPublicaService.cadastrarServoBancoGeralPublico(paroquiaId, request));
    }
}