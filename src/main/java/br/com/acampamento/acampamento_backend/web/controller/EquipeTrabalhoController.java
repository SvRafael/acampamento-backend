package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.EquipeTrabalhoService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EquipeTrabalhoController {

    private final EquipeTrabalhoService equipeService;

    @GetMapping("/edicoes/{edicaoId}/equipe")
    public ResponseEntity<List<InscricaoEquipeResponse>> listarEquipe(@PathVariable UUID edicaoId) {
        return ResponseEntity.ok(equipeService.listarEquipeDaEdicao(edicaoId));
    }

    @PostMapping("/edicoes/{edicaoId}/equipe")
    public ResponseEntity<InscricaoEquipeResponse> alocarServo(
            @PathVariable UUID edicaoId,
            @Valid @RequestBody AlocarServoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipeService.alocarServo(edicaoId, request));
    }

    @PatchMapping("/inscricoes-equipe/{inscricaoId}")
    public ResponseEntity<InscricaoEquipeResponse> atualizarAlocacao(
            @PathVariable UUID inscricaoId,
            @RequestBody AtualizarAlocacaoRequest request
    ) {
        return ResponseEntity.ok(equipeService.atualizarAlocacao(inscricaoId, request));
    }

    @DeleteMapping("/inscricoes-equipe/{inscricaoId}")
    public ResponseEntity<Void> cortarServo(@PathVariable UUID inscricaoId) {
        equipeService.cortarServoDaEdicao(inscricaoId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/inscricoes-equipe/{inscricaoId}/presencas")
    public ResponseEntity<InscricaoEquipeResponse> registrarPresenca(
            @PathVariable UUID inscricaoId,
            @Valid @RequestBody RegistrarPresencaRequest request
    ) {
        return ResponseEntity.ok(equipeService.registrarPresenca(inscricaoId, request));
    }
}