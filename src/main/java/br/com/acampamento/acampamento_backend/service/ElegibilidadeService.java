package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import br.com.acampamento.acampamento_backend.domain.entity.Pessoa;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.ElegibilidadeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ElegibilidadeService {

    private final ModalidadeParoquiaRepository modalidadeParoquiaRepository;

    private static final Map<String, Integer> RANK_PADRAO = Map.of(
            "MIRIM", 1,
            "FAC", 2,
            "JOAM", 3,
            "JUVENIL", 4,
            "SENIOR", 4
    );

    public ElegibilidadeDto validar(
            UUID paroquiaId,
            List<String> modalidadesConcluidas,
            String modalidadeAlvo
    ) {
        List<ModalidadeParoquia> frentesParoquia = paroquiaId != null
                ? modalidadeParoquiaRepository.findByParoquiaIdOrderByCriadoEmAsc(paroquiaId)
                : List.of();

        return validarComFrentes(modalidadesConcluidas, modalidadeAlvo, frentesParoquia);
    }

    public ElegibilidadeDto validar(
            Pessoa pessoa,
            String modalidadeAlvo,
            List<ModalidadeParoquia> frentesParoquia
    ) {
        List<String> concluidas = pessoa != null ? pessoa.getModalidadesConcluidas() : List.of();
        return validarComFrentes(concluidas, modalidadeAlvo, frentesParoquia);
    }

    private ElegibilidadeDto validarComFrentes(
            List<String> modalidadesConcluidas,
            String modalidadeAlvo,
            List<ModalidadeParoquia> frentesParoquia
    ) {
        if (modalidadeAlvo == null || modalidadeAlvo.isBlank()) {
            return new ElegibilidadeDto(true, "Apto");
        }

        List<ModalidadeParoquia> frentes = frentesParoquia != null ? frentesParoquia : List.of();
        String alvoUpper = modalidadeAlvo.trim().toUpperCase();

        ModalidadeParoquia alvo = frentes.stream()
                .filter(f -> f.getCodigo() != null && f.getCodigo().equalsIgnoreCase(alvoUpper))
                .findFirst()
                .orElse(null);

        if (alvo == null || alvo.getRequisitoCodigo() == null || alvo.getRequisitoCodigo().isBlank()) {
            return new ElegibilidadeDto(true, "Apto");
        }

        String reqUpper = alvo.getRequisitoCodigo().trim().toUpperCase();
        String nomeReq = frentes.stream()
                .filter(f -> f.getCodigo() != null && f.getCodigo().equalsIgnoreCase(reqUpper))
                .map(ModalidadeParoquia::getLabel)
                .findFirst()
                .orElse(reqUpper);

        List<String> concluidas = modalidadesConcluidas == null
                ? List.of()
                : modalidadesConcluidas.stream()
                    .filter(c -> c != null && !c.isBlank())
                    .map(c -> c.trim().toUpperCase())
                    .toList();

        if (concluidas.isEmpty()) {
            return new ElegibilidadeDto(false, "Exige ter concluído " + nomeReq + ".");
        }

        // 1. Correspondência direta (inclui ACAMPA_CASAIS, SENIOR e frentes customizadas)
        if (concluidas.contains(reqUpper)) {
            return new ElegibilidadeDto(true, "Apto");
        }

        // 2. Hierarquia padrão entre frentes juvenis/adolescentes
        if (!"SENIOR".equals(reqUpper) && RANK_PADRAO.containsKey(reqUpper)) {
            int rankExigido = RANK_PADRAO.get(reqUpper);
            boolean atendePorHierarquia = concluidas.stream()
                    .anyMatch(cod -> RANK_PADRAO.getOrDefault(cod, 0) >= rankExigido);

            if (atendePorHierarquia) {
                return new ElegibilidadeDto(true, "Apto");
            }
        }

        return new ElegibilidadeDto(
                false,
                "Exige ter concluído " + nomeReq + " (concluídos: " + String.join(", ", concluidas) + ")."
        );
    }
}