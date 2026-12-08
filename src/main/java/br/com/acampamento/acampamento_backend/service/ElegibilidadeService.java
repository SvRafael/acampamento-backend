package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.ElegibilidadeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ElegibilidadeService {

    private final ModalidadeParoquiaRepository modalidadeRepository;

    // Hierarquia padrão de caminhada:
    // Mirim (1) < FAC (2) < JOAM (3) < Juvenil (4) == Sênior (4)
    private static final Map<String, Integer> RANK_PADRAO = Map.of(
            "MIRIM", 1,
            "FAC", 2,
            "JOAM", 3,
            "JUVENIL", 4,
            "SENIOR", 4
    );

    public ElegibilidadeDto validar(
            UUID paroquiaId,
            String modalidadeConcluidaServo,
            String modalidadeAlvoEdicao,
            Boolean concluiuCasais
    ) {
        if (modalidadeAlvoEdicao == null || modalidadeAlvoEdicao.isBlank()) {
            return new ElegibilidadeDto(true, "Apto");
        }

        List<ModalidadeParoquia> modalidades =
                modalidadeRepository.findByParoquiaIdOrderByCriadoEmAsc(paroquiaId);

        Map<String, ModalidadeParoquia> mapa = new HashMap<>();
        for (ModalidadeParoquia m : modalidades) {
            mapa.put(m.getCodigo().toUpperCase(), m);
        }

        String alvoUpper = modalidadeAlvoEdicao.toUpperCase();
        ModalidadeParoquia alvo = mapa.get(alvoUpper);

        // Sem pré-requisito definido (ex: Mirim, Acampa de Casais, Acampa 2 ou liberado manualmente)
        if (alvo == null || alvo.getRequisitoCodigo() == null || alvo.getRequisitoCodigo().isBlank()) {
            return new ElegibilidadeDto(true, "Apto");
        }

        String reqUpper = alvo.getRequisitoCodigo().toUpperCase();

        // Caso a direção configure manualmente a exigência de Acampamento de Casais
        if ("ACAMPA_CASAIS".equals(reqUpper)) {
            boolean aptoCasais = Boolean.TRUE.equals(concluiuCasais)
                    || "ACAMPA_CASAIS".equalsIgnoreCase(modalidadeConcluidaServo);
            return aptoCasais
                    ? new ElegibilidadeDto(true, "Apto (concluiu Acampamento de Casais)")
                    : new ElegibilidadeDto(false, "Exige ter concluído o Acampamento de Casais.");
        }

        if (modalidadeConcluidaServo == null || modalidadeConcluidaServo.isBlank()) {
            return new ElegibilidadeDto(false, "Exige ter concluído " + nomeModalidade(mapa, reqUpper) + ".");
        }

        String servoUpper = modalidadeConcluidaServo.toUpperCase();

        // Caso a direção altere manualmente Sênior para exigir exclusivamente Sênior
        if ("SENIOR".equals(reqUpper)) {
            return "SENIOR".equals(servoUpper)
                    ? new ElegibilidadeDto(true, "Apto")
                    : new ElegibilidadeDto(false, "Exige ter concluído " + nomeModalidade(mapa, reqUpper) + ".");
        }

        // 1. Validação pela hierarquia padrão (Mirim < FAC < JOAM < Juvenil = Sênior)
        Integer rankServo = RANK_PADRAO.get(servoUpper);
        Integer rankRequisito = RANK_PADRAO.get(reqUpper);
        if (rankServo != null && rankRequisito != null) {
            if (rankServo >= rankRequisito) {
                return new ElegibilidadeDto(true, "Apto");
            }
            return new ElegibilidadeDto(
                    false,
                    "Exige ter concluído " + nomeModalidade(mapa, reqUpper) + " (atual: " + modalidadeConcluidaServo + ")."
            );
        }

        // 2. Fallback em grafo para modalidades customizadas criadas pela paróquia
        Set<String> niveisCobertos = new HashSet<>();
        String cursor = servoUpper;
        while (cursor != null && !niveisCobertos.contains(cursor)) {
            niveisCobertos.add(cursor);
            ModalidadeParoquia modAtual = mapa.get(cursor);
            cursor = (modAtual != null && modAtual.getRequisitoCodigo() != null)
                    ? modAtual.getRequisitoCodigo().toUpperCase()
                    : null;
        }

        if (niveisCobertos.contains(reqUpper)) {
            return new ElegibilidadeDto(true, "Apto");
        }

        return new ElegibilidadeDto(
                false,
                "Exige ter concluído " + nomeModalidade(mapa, reqUpper) + " (atual: " + modalidadeConcluidaServo + ")."
        );
    }

    private String nomeModalidade(Map<String, ModalidadeParoquia> mapa, String codigo) {
        ModalidadeParoquia m = mapa.get(codigo);
        return m != null ? m.getLabel() : codigo;
    }
}