package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.ParoquiaService;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/paroquia")
@RequiredArgsConstructor
public class ParoquiaController {

    private final ParoquiaService paroquiaService;

    @GetMapping("/me")
    public ResponseEntity<ParoquiaPublicaDto> minhaParoquia() {
        return ResponseEntity.ok(paroquiaService.obterMinhaParoquia());
    }

    @PostMapping("/upgrade-plano")
    public ResponseEntity<ParoquiaPublicaDto> upgradePlano(@RequestBody UpgradePlanoRequest request) {
        return ResponseEntity.ok(paroquiaService.fazerUpgradePlano(request));
    }

    @PutMapping("/recebimento")
    public ResponseEntity<Void> atualizarRecebimento(@RequestBody ConfigRecebimentoRequest request) {
        paroquiaService.atualizarConfigRecebimento(request);
        return ResponseEntity.noContent().build();
    }
}