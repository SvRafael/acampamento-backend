package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.service.ConfiguracaoFrenteService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import br.com.acampamento.acampamento_backend.web.dto.AuthDtos.ModalidadeResumoDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/configuracoes")
@RequiredArgsConstructor
public class ConfiguracaoController {

    private final ConfiguracaoFrenteService configService;

    @GetMapping("/equipes")
    public ResponseEntity<List<EquipeConfigResponse>> listarEquipes() {
        return ResponseEntity.ok(configService.listarEquipes());
    }

    @PostMapping("/equipes")
    public ResponseEntity<EquipeConfigResponse> salvarEquipe(@Valid @RequestBody EquipeConfigRequest request) {
        return ResponseEntity.ok(configService.salvarEquipe(request));
    }

    @DeleteMapping("/equipes/{codigo}")
    public ResponseEntity<Void> removerEquipe(@PathVariable String codigo) {
        configService.removerEquipe(codigo);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/equipes/restaurar-padrao")
    public ResponseEntity<List<EquipeConfigResponse>> restaurarPadrao() {
        return ResponseEntity.ok(configService.restaurarEquipesPadrao());
    }

    @PostMapping("/modalidades")
    public ResponseEntity<ModalidadeResumoDto> salvarModalidade(@Valid @RequestBody ModalidadeRequest request) {
        return ResponseEntity.ok(configService.salvarModalidadeParoquia(request));
    }
}