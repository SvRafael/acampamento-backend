package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.service.PassaporteService;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ConsultaPassaportePublicoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PassaporteController {

    private final PassaporteService passaporteService;
    private final TenantContext tenantContext;

    public record TokenAtualizacaoResponse(String token) {}

    @GetMapping("/pessoas")
    public ResponseEntity<List<PessoaResponse>> listarPessoasParoquia() {
        return ResponseEntity.ok(passaporteService.listarPessoasDaParoquiaAtiva());
    }

    @PostMapping("/pessoas")
    public ResponseEntity<PessoaResponse> salvarPessoa(@Valid @RequestBody PessoaRequest request) {
        Pessoa salva = passaporteService.salvarOuAtualizarPassaporte(request, tenantContext.getParoquiaId());
        return ResponseEntity.ok(passaporteService.toResponse(salva, tenantContext.getParoquiaId()));
    }

    @GetMapping("/pessoas/{id}/token-atualizacao")
    public ResponseEntity<TokenAtualizacaoResponse> gerarTokenAtualizacao(@PathVariable UUID id) {
        String token = passaporteService.gerarTokenAtualizacaoParaPessoa(id);
        return ResponseEntity.ok(new TokenAtualizacaoResponse(token));
    }

    @GetMapping("/public/passaporte")
    public ResponseEntity<ConsultaPassaportePublicoResponse> consultarPassaportePublico(
            @RequestParam String cpf,
            @RequestParam(required = false) String token
    ) {
        return ResponseEntity.ok(passaporteService.consultarPorCpfPublicoMascarado(cpf, token));
    }
}