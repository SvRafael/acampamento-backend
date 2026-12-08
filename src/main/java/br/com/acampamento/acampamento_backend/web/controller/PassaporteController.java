package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.service.PassaporteService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PassaporteController {

    private final PassaporteService passaporteService;
    private final TenantContext tenantContext;

    @GetMapping("/pessoas")
    public ResponseEntity<List<PessoaResponse>> listarPessoasParoquia() {
        return ResponseEntity.ok(passaporteService.listarPessoasDaParoquiaAtiva());
    }

    @PostMapping("/pessoas")
    public ResponseEntity<PessoaResponse> salvarPessoa(@Valid @RequestBody PessoaRequest request) {
        Pessoa salva = passaporteService.salvarOuAtualizarPassaporte(request, tenantContext.getParoquiaId());
        return ResponseEntity.ok(passaporteService.toResponse(salva, tenantContext.getParoquiaId()));
    }

    @GetMapping("/public/passaporte")
    public ResponseEntity<PessoaResponse> consultarPassaportePublico(@RequestParam String cpf) {
        return passaporteService.buscarPorCpfPublico(cpf)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}